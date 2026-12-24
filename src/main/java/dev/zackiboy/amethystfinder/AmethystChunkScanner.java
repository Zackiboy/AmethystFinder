package dev.zackiboy.amethystfinder;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Finds selected amethyst growth stages in loaded chunks near the player.
 * It scans only client-loaded chunks and never requests missing chunk data.
 */
public final class AmethystChunkScanner {
    private static final int AREA_CHUNK_RADIUS = 4; // 8x8 chunks = 128x128 blocks.
    private static final int SCAN_MIN_Y = -64;
    private static final int SCAN_MAX_Y = -40;

    private static final Map<Long, LevelChunk> LOADED_CHUNKS = new HashMap<>();
    private static final Map<Long, List<BlockPos>> FOUND_BY_CHUNK = new HashMap<>();
    private static final Set<Long> SCANNED_CHUNKS = new HashSet<>();
    private static final Set<Long> QUEUED_CHUNKS = new HashSet<>();
    private static final Queue<Long> PENDING_SCANS = new ArrayDeque<>();

    private static int playerChunkX = Integer.MIN_VALUE;
    private static int playerChunkZ = Integer.MIN_VALUE;
    private static int validationTicks;
    private static int fullRescanTicks;

    private AmethystChunkScanner() {
    }

    public static synchronized void onChunkLoaded(LevelChunk chunk) {
        long key = chunk.getPos().toLong();
        LOADED_CHUNKS.put(key, chunk);
        SCANNED_CHUNKS.remove(key);
        FOUND_BY_CHUNK.remove(key);
        queueIfInArea(key, chunk);
    }

    public static synchronized void onChunkUnloaded(LevelChunk chunk) {
        long key = chunk.getPos().toLong();
        LOADED_CHUNKS.remove(key, chunk);
        FOUND_BY_CHUNK.remove(key);
        SCANNED_CHUNKS.remove(key);
        QUEUED_CHUNKS.remove(key);
        PENDING_SCANS.remove(key);
    }

    public static synchronized void rescanLoadedChunks() {
        FOUND_BY_CHUNK.clear();
        SCANNED_CHUNKS.clear();
        QUEUED_CHUNKS.clear();
        PENDING_SCANS.clear();
        for (Map.Entry<Long, LevelChunk> entry : LOADED_CHUNKS.entrySet()) {
            queueIfInArea(entry.getKey(), entry.getValue());
        }
    }

    public static synchronized void clear() {
        LOADED_CHUNKS.clear();
        FOUND_BY_CHUNK.clear();
        SCANNED_CHUNKS.clear();
        QUEUED_CHUNKS.clear();
        PENDING_SCANS.clear();
        playerChunkX = Integer.MIN_VALUE;
        playerChunkZ = Integer.MIN_VALUE;
        validationTicks = 0;
        fullRescanTicks = 0;
    }

    /**
     * Called once per client tick. It queues newly entered chunks and scans at
     * most one loaded chunk per tick, then periodically removes mined clusters.
     */
    public static synchronized void refreshKnownClusters(Minecraft client) {
        if (client.level == null || client.player == null
                || client.level.dimension() != Level.OVERWORLD) {
            clear();
            return;
        }

        if (!AmethystFinderConfig.isEnabled()) {
            FOUND_BY_CHUNK.clear();
            SCANNED_CHUNKS.clear();
            QUEUED_CHUNKS.clear();
            PENDING_SCANS.clear();
            return;
        }

        int currentChunkX = client.player.blockPosition().getX() >> 4;
        int currentChunkZ = client.player.blockPosition().getZ() >> 4;
        if (currentChunkX != playerChunkX || currentChunkZ != playerChunkZ) {
            playerChunkX = currentChunkX;
            playerChunkZ = currentChunkZ;
        }

        // Only chunks in the 8x8 area around the player's current chunk are candidates.
        for (Map.Entry<Long, LevelChunk> entry : LOADED_CHUNKS.entrySet()) {
            long key = entry.getKey();
            LevelChunk chunk = entry.getValue();
            if (isInsideArea(chunk)) {
                queueIfInArea(key, chunk);
            } else {
                FOUND_BY_CHUNK.remove(key);
                SCANNED_CHUNKS.remove(key);
                QUEUED_CHUNKS.remove(key);
                PENDING_SCANS.remove(key);
            }
        }

        Long nextKey = PENDING_SCANS.poll();
        if (nextKey != null) {
            QUEUED_CHUNKS.remove(nextKey);
            LevelChunk chunk = LOADED_CHUNKS.get(nextKey);
            if (chunk != null && isInsideArea(chunk)) {
                scanChunk(chunk);
                SCANNED_CHUNKS.add(nextKey);
            }
        }

        if (++validationTicks >= 40) {
            validationTicks = 0;
            validateFoundClusters(client);
        }

        // Re-scan loaded chunks periodically so newly grown clusters are found too.
        if (++fullRescanTicks >= AmethystFinderConfig.getFullRescanIntervalTicks()) {
            fullRescanTicks = 0;
            for (Map.Entry<Long, LevelChunk> entry : LOADED_CHUNKS.entrySet()) {
                if (isInsideArea(entry.getValue())) {
                    SCANNED_CHUNKS.remove(entry.getKey());
                    queueIfInArea(entry.getKey(), entry.getValue());
                }
            }
        }
    }

    private static void queueIfInArea(long key, LevelChunk chunk) {
        if (AmethystFinderConfig.isEnabled() && isInsideArea(chunk)
                && !SCANNED_CHUNKS.contains(key) && QUEUED_CHUNKS.add(key)) {
            PENDING_SCANS.add(key);
        }
    }

    private static boolean isInsideArea(LevelChunk chunk) {
        int chunkX = chunk.getPos().x;
        int chunkZ = chunk.getPos().z;
        return chunkX >= playerChunkX - AREA_CHUNK_RADIUS
                && chunkX < playerChunkX + AREA_CHUNK_RADIUS
                && chunkZ >= playerChunkZ - AREA_CHUNK_RADIUS
                && chunkZ < playerChunkZ + AREA_CHUNK_RADIUS;
    }

    private static void scanChunk(LevelChunk chunk) {
        int minY = Math.max(SCAN_MIN_Y, chunk.getMinY());
        int maxY = Math.min(SCAN_MAX_Y, chunk.getMaxY());

        List<BlockPos> found = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int y = minY; y <= maxY; y++) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    cursor.set(chunk.getPos().x * 16 + x, y, chunk.getPos().z * 16 + z);
                    if (AmethystFinderConfig.matches(chunk.getBlockState(cursor))) {
                        found.add(cursor.immutable());
                    }
                }
            }
        }

        long key = chunk.getPos().toLong();
        if (found.isEmpty()) {
            FOUND_BY_CHUNK.remove(key);
        } else {
            FOUND_BY_CHUNK.put(key, Collections.unmodifiableList(found));
        }
    }

    private static void validateFoundClusters(Minecraft client) {
        // Use the iterator for removals: mutating the backing HashMap directly
        // during enhanced-for iteration can crash when more entries follow.
        Iterator<Map.Entry<Long, List<BlockPos>>> iterator =
                FOUND_BY_CHUNK.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Long, List<BlockPos>> entry = iterator.next();
            List<BlockPos> stillPresent = new ArrayList<>();
            for (BlockPos pos : entry.getValue()) {
                if (AmethystFinderConfig.matches(client.level.getBlockState(pos))) {
                    stillPresent.add(pos);
                }
            }

            if (stillPresent.isEmpty()) {
                iterator.remove();
            } else if (stillPresent.size() != entry.getValue().size()) {
                entry.setValue(Collections.unmodifiableList(stillPresent));
            }
        }
    }

    public static synchronized List<BlockPos> getFoundClusters() {
        List<BlockPos> result = new ArrayList<>();
        for (List<BlockPos> positions : FOUND_BY_CHUNK.values()) {
            result.addAll(positions);
        }
        return Collections.unmodifiableList(result);
    }

    public static synchronized int getFoundChunkCount() {
        return FOUND_BY_CHUNK.size();
    }
}
