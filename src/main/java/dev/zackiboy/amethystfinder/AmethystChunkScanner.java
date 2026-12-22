package dev.zackiboy.amethystfinder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Finds fully grown amethyst clusters in chunks already supplied to the client.
 * This deliberately never requests or reads chunks that the server has not sent.
 */
public final class AmethystChunkScanner {
    // The requested scan band in the Overworld: from the bottom of the world
    // through Y=31. Keep these as constants because LevelChunk does not expose
    // the Level build-height accessors directly in the current mappings.
    private static final int MIN_SCAN_Y = -64;
    private static final int MAX_SCAN_Y_EXCLUSIVE = 32;

    private static final Map<Long, List<BlockPos>> FOUND_BY_CHUNK = new ConcurrentHashMap<>();

    private AmethystChunkScanner() {
    }

    public static void onChunkLoaded(LevelChunk chunk) {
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

    public static void onChunkUnloaded(LevelChunk chunk) {
        FOUND_BY_CHUNK.remove(chunk.getPos().toLong());
    }

    /** Returns an immutable snapshot of cluster positions in currently loaded chunks. */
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
