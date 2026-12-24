package dev.zackiboy.amethystfinder;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Incrementally highlights selected block types in chunks that are already loaded
 * by the client. It never requests chunks or accesses server-side chunk data.
 */
public final class BlockEspScanner {
    private static final int BLOCKS_PER_SLICE = 16;
    private static final int RESCAN_INTERVAL_TICKS = 600;
    private static final Map<Long, LevelChunk> LOADED_CHUNKS = new HashMap<>();
    private static final Map<Long, List<Highlight>> HIGHLIGHTS = new HashMap<>();
    private static final Queue<ScanTask> QUEUE = new ArrayDeque<>();
    private static int refreshTicks;

    private BlockEspScanner() {
    }

    public static synchronized void onChunkLoaded(LevelChunk chunk) {
        long key = chunk.getPos().toLong();
        LOADED_CHUNKS.put(key, chunk);
        HIGHLIGHTS.remove(key);
        QUEUE.removeIf(task -> task.chunk == chunk);
        QUEUE.add(new ScanTask(chunk, chunk.getMinY()));
        refreshTicks = 0;
    }

    public static synchronized void onChunkUnloaded(LevelChunk chunk) {
        long key = chunk.getPos().toLong();
        LOADED_CHUNKS.remove(key, chunk);
        HIGHLIGHTS.remove(key);
        QUEUE.removeIf(task -> task.chunk == chunk);
    }

    public static synchronized void clear() {
        LOADED_CHUNKS.clear();
        HIGHLIGHTS.clear();
        QUEUE.clear();
        refreshTicks = 0;
    }

    /** Restart scans after the selected block types or colours change. */
    public static synchronized void rescanLoadedChunks() {
        QUEUE.clear();
        HIGHLIGHTS.clear();
        refreshTicks = 0;
        for (LevelChunk chunk : LOADED_CHUNKS.values()) {
            QUEUE.add(new ScanTask(chunk, chunk.getMinY()));
        }
    }

    /**
     * Processes at most one 16-block-high slice per client tick. When the queue
     * becomes idle it periodically rechecks loaded chunks, catching blocks placed
     * or mined while the player remains in the same area.
     */
    public static synchronized void tick() {
        Map<Block, Integer> enabled = BlockEspConfig.enabledBlocks();

        if (QUEUE.isEmpty()) {
            if (enabled.isEmpty()) {
                refreshTicks = 0;
                HIGHLIGHTS.clear();
                return;
            }
            if (++refreshTicks >= RESCAN_INTERVAL_TICKS) {
                refreshTicks = 0;
                for (LevelChunk chunk : LOADED_CHUNKS.values()) {
                    QUEUE.add(new ScanTask(chunk, chunk.getMinY()));
                }
            }
        } else {
            refreshTicks = 0;
        }

        ScanTask task = QUEUE.poll();
        if (task == null) {
            return;
        }

        long key = task.chunk.getPos().toLong();
        if (LOADED_CHUNKS.get(key) != task.chunk) {
            return;
        }

        if (enabled.isEmpty()) {
            HIGHLIGHTS.remove(key);
            return;
        }

        int yEnd = Math.min(task.nextY + BLOCKS_PER_SLICE, task.chunk.getMaxY() + 1);
        List<Highlight> found = task.found;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        boolean undergroundLightFinder = SearchPresetModules.isLightFinderEnabled();

        for (int y = task.nextY; y < yEnd; y++) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    cursor.set(task.chunk.getPos().x * 16 + x, y,
                            task.chunk.getPos().z * 16 + z);
                    var state = task.chunk.getBlockState(cursor);
                    Block block = state.getBlock();
                    Integer color = enabled.get(block);

                    if (undergroundLightFinder && state.getLightEmission() > 0) {
                        int surfaceY = task.chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                        if (y < surfaceY) {
                            found.add(new Highlight(cursor.immutable(), block,
                                    SearchPresetModules.LIGHT_FINDER_COLOR));
                        }
                    } else if (color != null
                            && !(undergroundLightFinder && SearchPresetModules.isLightFinderBlock(block))) {
                        found.add(new Highlight(cursor.immutable(), block, color));
                    }
                }
            }
        }

        if (yEnd < task.chunk.getMaxY() + 1) {
            QUEUE.add(new ScanTask(task.chunk, yEnd, found));
        } else {
            HIGHLIGHTS.put(key, Collections.unmodifiableList(new ArrayList<>(found)));
        }
    }

    public static synchronized List<Highlight> getHighlights() {
        List<Highlight> result = new ArrayList<>();
        for (List<Highlight> chunkHighlights : HIGHLIGHTS.values()) {
            result.addAll(chunkHighlights);
        }
        return result;
    }

    /** Clears cached scan results without forgetting which chunks are loaded. */
    public static synchronized void clearHighlights() {
        HIGHLIGHTS.clear();
        QUEUE.clear();
        refreshTicks = 0;
    }

    /** Returns only cached highlights from chunks close enough to be rendered. */
    public static synchronized List<Highlight> getHighlightsNear(
            int centerChunkX, int centerChunkZ, int radiusChunks) {
        List<Highlight> result = new ArrayList<>();
        for (Map.Entry<Long, List<Highlight>> entry : HIGHLIGHTS.entrySet()) {
            long key = entry.getKey();
            // ChunkPos.toLong() stores X in the low 32 bits and Z in the high 32 bits.
            int chunkX = (int) key;
            int chunkZ = (int) (key >> 32);
            if (Math.abs(chunkX - centerChunkX) <= radiusChunks
                    && Math.abs(chunkZ - centerChunkZ) <= radiusChunks) {
                result.addAll(entry.getValue());
            }
        }
        return result;
    }

    public record Highlight(BlockPos position, Block block, int argb) {
    }

    private static final class ScanTask {
        private final LevelChunk chunk;
        private final int nextY;
        private final List<Highlight> found;

        private ScanTask(LevelChunk chunk, int nextY) {
            this(chunk, nextY, new ArrayList<>());
        }

        private ScanTask(LevelChunk chunk, int nextY, List<Highlight> found) {
            this.chunk = chunk;
            this.nextY = nextY;
            this.found = found;
        }
    }
}
