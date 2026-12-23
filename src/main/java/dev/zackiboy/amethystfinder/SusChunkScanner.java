package dev.zackiboy.amethystfinder;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Counts selected storage blocks in chunks already loaded by the client.
 * Each tick scans a 16-block-high slice; it never asks the server for hidden chunks.
 */
public final class SusChunkScanner {
    private static final int AREA_RADIUS_CHUNKS = 8;
    private static final int SLICE_HEIGHT = 16;
    private static final int RESCAN_INTERVAL_TICKS = 1200;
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

    public static synchronized void tick(Minecraft client) {
        if (client.level == null || client.player == null || client.level.dimension() != Level.OVERWORLD) {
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

        if (++refreshTicks >= RESCAN_INTERVAL_TICKS) {
            refreshTicks = 0;
            rescanLoadedChunks();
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
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int y = task.nextY; y < yEnd; y++) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    cursor.set(task.chunk.getPos().x * 16 + x, y,
                            task.chunk.getPos().z * 16 + z);
                    Block block = task.chunk.getBlockState(cursor).getBlock();
                    if (SusChunkFinderConfig.isMonitored(block)) count++;
                }
            }
        }

        if (yEnd < task.chunk.getMaxY() + 1) {
            QUEUE.add(new ScanTask(task.chunk, yEnd, count));
        } else {
            COUNTS.put(key, count);
            QUEUED.remove(key);
        }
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
            result.add(new ChunkMarker((int) (key >> 32), (int) key, entry.getValue()));
        }
        return List.copyOf(result);
    }

    public record ChunkMarker(int chunkX, int chunkZ, int count) {}

    private record ScanTask(LevelChunk chunk, int nextY, int count) {}
}
