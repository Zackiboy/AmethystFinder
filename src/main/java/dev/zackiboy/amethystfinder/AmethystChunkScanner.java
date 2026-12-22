package dev.zackiboy.amethystfinder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Finds fully-grown amethyst clusters only in chunks already loaded by the client.
 * It never requests missing chunks or reads server-side/unloaded chunk data.
 */
public final class AmethystChunkScanner {
    // Amethyst geodes generate in this vertical band in the Overworld.
    private static final int SCAN_MIN_Y = -64;
    private static final int SCAN_MAX_Y_EXCLUSIVE = 32;

    private static final Map<Long, List<BlockPos>> FOUND_BY_CHUNK = new ConcurrentHashMap<>();

    private AmethystChunkScanner() {
    }

    public static void onChunkLoaded(LevelChunk chunk) {
        scanChunk(chunk);
    }

    public static void onChunkUnloaded(LevelChunk chunk) {
        FOUND_BY_CHUNK.remove(chunk.getPos().toLong());
    }

    /**
     * Revalidates only previously discovered positions. A mined cluster therefore
     * disappears without scanning or requesting any additional chunk data.
     */
    public static void refreshKnownClusters(Minecraft client) {
        if (client.level == null || client.player == null
                || client.level.dimension() != Level.OVERWORLD) {
            FOUND_BY_CHUNK.clear();
            return;
        }

        for (Map.Entry<Long, List<BlockPos>> entry : FOUND_BY_CHUNK.entrySet()) {
            List<BlockPos> stillPresent = new ArrayList<>();
            for (BlockPos pos : entry.getValue()) {
                if (client.level.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4)
                        && client.level.getBlockState(pos).is(Blocks.AMETHYST_CLUSTER)) {
                    stillPresent.add(pos);
                }
            }

            if (stillPresent.isEmpty()) {
                FOUND_BY_CHUNK.remove(entry.getKey(), entry.getValue());
            } else if (stillPresent.size() != entry.getValue().size()) {
                FOUND_BY_CHUNK.replace(entry.getKey(), entry.getValue(),
                        Collections.unmodifiableList(stillPresent));
            }
        }
    }

    private static void scanChunk(LevelChunk chunk) {
        int chunkX = chunk.getPos().x;
        int chunkZ = chunk.getPos().z;

        // Respect this world's actual build limits while keeping the geode scan band.
        int minY = Math.max(SCAN_MIN_Y, chunk.getMinY());
        int maxYExclusive = Math.min(SCAN_MAX_Y_EXCLUSIVE, chunk.getMaxY() + 1);

        List<BlockPos> found = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int y = minY; y < maxYExclusive; y++) {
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
