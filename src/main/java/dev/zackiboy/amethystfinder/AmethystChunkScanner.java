package dev.zackiboy.amethystfinder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Finds fully-grown amethyst clusters in chunks already loaded by the client.
 * It never requests missing chunks or reads server-side/unloaded chunk data.
 */
public final class AmethystChunkScanner {
    private static final int MIN_SCAN_Y = -64;
    private static final int MAX_SCAN_Y_EXCLUSIVE = 32;
    private static final int RESCAN_RADIUS = 3;

    private static final Map<Long, List<BlockPos>> FOUND_BY_CHUNK = new ConcurrentHashMap<>();

    private AmethystChunkScanner() {
    }

    public static void onChunkLoaded(LevelChunk chunk) {
        scanChunk(chunk);
    }

    public static void onChunkUnloaded(LevelChunk chunk) {
        FOUND_BY_CHUNK.remove(chunk.getPos().toLong());
    }

    public static void rescanAround(Minecraft client) {
        if (client.level == null || client.player == null
                || client.level.dimension() != Level.OVERWORLD) {
            FOUND_BY_CHUNK.clear();
            return;
        }

        int centerX = client.player.chunkPosition().x;
        int centerZ = client.player.chunkPosition().z;
        for (int x = centerX - RESCAN_RADIUS; x <= centerX + RESCAN_RADIUS; x++) {
            for (int z = centerZ - RESCAN_RADIUS; z <= centerZ + RESCAN_RADIUS; z++) {
                // false is important: this only returns chunks already present client-side.
                LevelChunk chunk = client.level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
                if (chunk != null) {
                    scanChunk(chunk);
                } else {
                    FOUND_BY_CHUNK.remove(ChunkPos.asLong(x, z));
                }
            }
        }
    }

    private static void scanChunk(LevelChunk chunk) {
        int chunkX = chunk.getPos().x;
        int chunkZ = chunk.getPos().z;

        List<BlockPos> found = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int y = MIN_SCAN_Y; y < MAX_SCAN_Y_EXCLUSIVE; y++) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    cursor.set(chunkX * 16 + x, y, chunkZ * 16 + z);
                    if (chunk.getBlockState(cursor).is(Blocks.AMETHYST_CLUSTER)) {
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

    public static List<BlockPos> getFoundClusters() {
        List<BlockPos> result = new ArrayList<>();
        for (List<BlockPos> positions : FOUND_BY_CHUNK.values()) {
            result.addAll(positions);
        }
        return Collections.unmodifiableList(result);
    }

    public static int getFoundChunkCount() {
        return FOUND_BY_CHUNK.size();
    }
}
