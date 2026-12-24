package dev.zackiboy.amethystfinder;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Comparator;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Scores base-like infrastructure and tunnel geometry in chunks already loaded by the client.
 * Each tick scans a 16-block-high slice; it never asks the server for hidden chunks.
 */
public final class SusChunkScanner {
    private static final int AREA_RADIUS_CHUNKS = 8;
    private static final int SLICE_HEIGHT = 16;
    private static final Map<Long, LevelChunk> LOADED = new HashMap<>();
    private static final Map<Long, Integer> COUNTS = new HashMap<>();
    private static final Queue<ScanTask> QUEUE = new ArrayDeque<>();
    private static final Set<Long> QUEUED = new HashSet<>();
    private static int centerChunkX = Integer.MIN_VALUE;
    private static int centerChunkZ = Integer.MIN_VALUE;
    private static int refreshTicks;

    private SusChunkScanner() {}

    public static synchronized void onChunkLoaded(LevelChunk chunk) {
        long key = chunk.getPos().toLong();
        LOADED.put(key, chunk);
        COUNTS.remove(key);
        enqueue(key, chunk);
    }

    public static synchronized void onChunkUnloaded(LevelChunk chunk) {
        long key = chunk.getPos().toLong();
        LOADED.remove(key, chunk);
        COUNTS.remove(key);
        QUEUED.remove(key);
        QUEUE.removeIf(task -> task.chunk == chunk);
    }

    public static synchronized void clear() {
        LOADED.clear();
        COUNTS.clear();
        QUEUE.clear();
        QUEUED.clear();
        centerChunkX = Integer.MIN_VALUE;
        centerChunkZ = Integer.MIN_VALUE;
        refreshTicks = 0;
    }

    public static synchronized void rescanLoadedChunks() {
        COUNTS.clear();
        QUEUE.clear();
        QUEUED.clear();
        refreshTicks = 0;
        for (Map.Entry<Long, LevelChunk> entry : LOADED.entrySet()) {
            enqueue(entry.getKey(), entry.getValue());
        }
    }

    /**
     * Queue periodic refreshes without restarting in-progress slices. The old
     * full reset could starve chunks near the end of a large loaded area because
     * it restarted the queue before every chunk had completed.
     */
    private static void queuePeriodicRefresh() {
        for (Map.Entry<Long, LevelChunk> entry : LOADED.entrySet()) {
            long key = entry.getKey();
            LevelChunk chunk = entry.getValue();
            if (!insideArea(chunk)) continue;
            COUNTS.remove(key);
            if (QUEUED.add(key)) {
                QUEUE.add(new ScanTask(chunk, chunk.getMinY(), 0));
            }
        }
    }

    public static synchronized void tick(Minecraft client) {
        if (client.level == null || client.player == null) {
            clear();
            return;
        }
        if (!SusChunkFinderConfig.isEnabled()) {
            COUNTS.clear();
            QUEUE.clear();
            QUEUED.clear();
            return;
        }

        int nextX = client.player.blockPosition().getX() >> 4;
        int nextZ = client.player.blockPosition().getZ() >> 4;
        if (nextX != centerChunkX || nextZ != centerChunkZ) {
            centerChunkX = nextX;
            centerChunkZ = nextZ;
            rescanLoadedChunks();
        }

        for (Map.Entry<Long, LevelChunk> entry : LOADED.entrySet()) {
            if (insideArea(entry.getValue())) {
                enqueue(entry.getKey(), entry.getValue());
            } else {
                COUNTS.remove(entry.getKey());
            }
        }

        if (++refreshTicks >= SusChunkFinderConfig.getRescanIntervalTicks()) {
            refreshTicks = 0;
            queuePeriodicRefresh();
        }

        ScanTask task = QUEUE.poll();
        if (task == null) return;
        long key = task.chunk.getPos().toLong();
        if (LOADED.get(key) != task.chunk || !insideArea(task.chunk)) {
            QUEUED.remove(key);
            return;
        }

        int yEnd = Math.min(task.nextY + SLICE_HEIGHT, task.chunk.getMaxY() + 1);
        int count = task.count;
        int tunnelPoints = task.tunnelPoints;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int y = task.nextY; y < yEnd; y++) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    cursor.set(task.chunk.getPos().x * 16 + x, y,
                            task.chunk.getPos().z * 16 + z);
                    count += SusChunkFinderConfig.getEvidenceWeight(task.chunk.getBlockState(cursor).getBlock());
                    if (tunnelPoints < 12 && SusChunkFinderConfig.isTunnelEvidenceEnabled()
                            && isLikelyTunnelSegment(task.chunk, cursor)) {
                        count++;
                        tunnelPoints++;
                    }
                }
            }
        }

        if (yEnd < task.chunk.getMaxY() + 1) {
            QUEUE.add(new ScanTask(task.chunk, yEnd, count, tunnelPoints));
        } else {
            COUNTS.put(key, count);
            QUEUED.remove(key);
        }
    }

    /**
     * Looks for a mined 1x2 passage with a floor, roof and side walls.
     * It checks only this already-loaded chunk and avoids chunk-edge reads.
     */
    private static boolean isLikelyTunnelSegment(LevelChunk chunk, BlockPos pos) {
        int localX = pos.getX() & 15;
        int localZ = pos.getZ() & 15;
        if (localX < 2 || localX > 13 || localZ < 2 || localZ > 13
                || pos.getY() > 63 || pos.getY() < chunk.getMinY() + 1) {
            return false;
        }

        if (!isPassageCell(chunk, pos, true) && !isPassageCell(chunk, pos, false)) {
            return false;
        }
        return hasPassageRun(chunk, pos, true) || hasPassageRun(chunk, pos, false);
    }

    /** axisX=true means the tunnel runs along X; false means along Z. */
    private static boolean isPassageCell(LevelChunk chunk, BlockPos pos, boolean axisX) {
        BlockPos sideA = pos.relative(axisX
                ? net.minecraft.core.Direction.NORTH : net.minecraft.core.Direction.WEST);
        BlockPos sideB = pos.relative(axisX
                ? net.minecraft.core.Direction.SOUTH : net.minecraft.core.Direction.EAST);
        return chunk.getBlockState(pos).isAir()
                && chunk.getBlockState(pos.above()).isAir()
                && chunk.getBlockState(pos.below()).isSolid()
                && chunk.getBlockState(pos.above(2)).isSolid()
                && chunk.getBlockState(sideA).isSolid()
                && chunk.getBlockState(sideB).isSolid();
    }

    private static boolean hasPassageRun(LevelChunk chunk, BlockPos pos, boolean axisX) {
        net.minecraft.core.Direction forward = axisX
                ? net.minecraft.core.Direction.EAST : net.minecraft.core.Direction.SOUTH;
        net.minecraft.core.Direction backward = forward.getOpposite();
        int forwardRun = 0;
        int backwardRun = 0;
        for (int step = 1; step <= 2; step++) {
            if (isPassageCell(chunk, pos.relative(forward, step), axisX)) forwardRun++;
            else break;
        }
        for (int step = 1; step <= 2; step++) {
            if (isPassageCell(chunk, pos.relative(backward, step), axisX)) backwardRun++;
            else break;
        }
        return forwardRun >= 2 || backwardRun >= 2
                || (forwardRun >= 1 && backwardRun >= 1);
    }

    private static void enqueue(long key, LevelChunk chunk) {
        if (SusChunkFinderConfig.isEnabled() && insideArea(chunk)
                && !COUNTS.containsKey(key) && QUEUED.add(key)) {
            QUEUE.add(new ScanTask(chunk, chunk.getMinY(), 0));
        }
    }

    private static boolean insideArea(LevelChunk chunk) {
        int x = chunk.getPos().x;
        int z = chunk.getPos().z;
        return Math.abs(x - centerChunkX) <= AREA_RADIUS_CHUNKS
                && Math.abs(z - centerChunkZ) <= AREA_RADIUS_CHUNKS;
    }

    public static synchronized List<ChunkMarker> getSuspiciousChunks() {
        int minimum = SusChunkFinderConfig.getMinimumCount();
        List<ChunkMarker> result = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : COUNTS.entrySet()) {
            if (entry.getValue() < minimum) continue;
            long key = entry.getKey();
            // ChunkPos.toLong packs X in the low 32 bits and Z in the high 32 bits.
            result.add(new ChunkMarker((int) key, (int) (key >> 32), entry.getValue()));
        }
        result.sort(Comparator.comparingInt(ChunkMarker::count).reversed()
                .thenComparingInt(ChunkMarker::chunkX)
                .thenComparingInt(ChunkMarker::chunkZ));
        return List.copyOf(result);
    }

    public record ChunkMarker(int chunkX, int chunkZ, int count) {}

    private record ScanTask(LevelChunk chunk, int nextY, int count, int tunnelPoints) {
        private ScanTask(LevelChunk chunk, int nextY, int count) {
            this(chunk, nextY, count, 0);
        }
    }
}
