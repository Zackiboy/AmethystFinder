package dev.zackiboy.amethystfinder;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Base and storage finder presets. All outlines come from BlockEspScanner,
 * which only scans chunks already loaded by the client.
 */
public final class BaseFinderModules {
    private static final int STORAGE_COLOUR = 0xFF55DDFF;
    private static final int CLUE_COLOUR = 0xFFFFB454;
    private static final int ADVANCED_CLUE_COLOUR = 0xFFAA88FF;
    private static final Set<String> STORAGE_IDS = collectIds(true);
    private static final Set<String> BASE_CLUE_IDS = collectIds(false);
    private static final Set<String> ADVANCED_CLUE_IDS = collectAdvancedIds();
    private static boolean hudEnabled;
    private static boolean hudShowCounts = true;
    private static boolean hudShowNearest = true;
    private static final int[] HUD_REFRESH_TICKS = {5, 10, 20, 40};
    private static int hudRefreshIndex = 1;
    private static int refreshTicks;
    private static int cachedStorageCount;
    private static int cachedClueCount;
    private static int cachedAdvancedClueCount;
    private static BlockPos cachedNearestStorage;

    private BaseFinderModules() {}

    private static Set<String> collectIds(boolean storage) {
        Set<String> ids = new LinkedHashSet<>();
        for (var block : BuiltInRegistries.BLOCK) {
            String id = BuiltInRegistries.BLOCK.getKey(block).toString();
            if (storage) {
                if (id.equals("minecraft:chest")
                        || id.equals("minecraft:trapped_chest")
                        || id.equals("minecraft:ender_chest")
                        || id.equals("minecraft:barrel")
                        || id.equals("minecraft:hopper")
                        || id.endsWith("_shulker_box")) {
                    ids.add(id);
                }
            } else if (id.equals("minecraft:crafting_table")
                    || id.equals("minecraft:furnace")
                    || id.equals("minecraft:blast_furnace")
                    || id.equals("minecraft:smoker")
                    || id.equals("minecraft:brewing_stand")
                    || id.equals("minecraft:enchanting_table")
                    || id.equals("minecraft:anvil")
                    || id.equals("minecraft:chipped_anvil")
                    || id.equals("minecraft:damaged_anvil")
                    || id.equals("minecraft:smithing_table")
                    || id.equals("minecraft:stonecutter")
                    || id.equals("minecraft:grindstone")
                    || id.equals("minecraft:loom")
                    || id.equals("minecraft:cartography_table")
                    || id.equals("minecraft:lectern")
                    || id.equals("minecraft:chiseled_bookshelf")
                    || id.equals("minecraft:composter")
                    || id.equals("minecraft:decorated_pot")
                    || id.endsWith("_bed")
                    || id.endsWith("_sign")
                    || id.endsWith("_banner")) {
                ids.add(id);
            }
        }
        return Set.copyOf(ids);
    }

    public static boolean isStorageEspEnabled() {
        return !STORAGE_IDS.isEmpty() && STORAGE_IDS.stream().allMatch(BlockEspConfig::isEnabled);
    }

    public static void toggleStorageEsp() {
        setStorageEspEnabled(!isStorageEspEnabled());
    }

    public static void setStorageEspEnabled(boolean enabled) {
        BlockEspConfig.setColorForIds(STORAGE_IDS, STORAGE_COLOUR);
        BlockEspConfig.setEnabledForIds(STORAGE_IDS, enabled);
        BlockEspScanner.rescanLoadedChunks();
    }

    public static boolean isBaseCluesEnabled() {
        return !BASE_CLUE_IDS.isEmpty() && BASE_CLUE_IDS.stream().allMatch(BlockEspConfig::isEnabled);
    }

    public static void toggleBaseClues() {
        setBaseCluesEnabled(!isBaseCluesEnabled());
    }

    public static void setBaseCluesEnabled(boolean enabled) {
        BlockEspConfig.setColorForIds(BASE_CLUE_IDS, CLUE_COLOUR);
        BlockEspConfig.setEnabledForIds(BASE_CLUE_IDS, enabled);
        BlockEspScanner.rescanLoadedChunks();
    }

    private static Set<String> collectAdvancedIds() {
        Set<String> ids = new LinkedHashSet<>();
        for (var block : BuiltInRegistries.BLOCK) {
            String id = BuiltInRegistries.BLOCK.getKey(block).toString();
            if (id.equals("minecraft:respawn_anchor")
                    || id.equals("minecraft:beacon")
                    || id.equals("minecraft:lodestone")
                    || id.equals("minecraft:conduit")
                    || id.equals("minecraft:bell")
                    || id.equals("minecraft:trial_spawner")
                    || id.equals("minecraft:vault")
                    || id.equals("minecraft:crafter")
                    || id.equals("minecraft:sculk_sensor")
                    || id.equals("minecraft:calibrated_sculk_sensor")
                    || id.equals("minecraft:nether_portal")
                    || id.equals("minecraft:end_portal_frame")) {
                ids.add(id);
            }
        }
        return Set.copyOf(ids);
    }

    public static boolean isAdvancedCluesEnabled() {
        return !ADVANCED_CLUE_IDS.isEmpty()
                && ADVANCED_CLUE_IDS.stream().allMatch(BlockEspConfig::isEnabled);
    }

    public static void toggleAdvancedClues() {
        setAdvancedCluesEnabled(!isAdvancedCluesEnabled());
    }

    public static void setAdvancedCluesEnabled(boolean enabled) {
        BlockEspConfig.setColorForIds(ADVANCED_CLUE_IDS, ADVANCED_CLUE_COLOUR);
        BlockEspConfig.setEnabledForIds(ADVANCED_CLUE_IDS, enabled);
        BlockEspScanner.rescanLoadedChunks();
    }

    public static boolean isHudEnabled() {
        return hudEnabled;
    }

    public static void toggleHud() {
        hudEnabled = !hudEnabled;
    }

    public static int getHudRefreshTicks() { return HUD_REFRESH_TICKS[Math.floorMod(hudRefreshIndex, HUD_REFRESH_TICKS.length)]; }
    public static void cycleHudRefreshTicks() { hudRefreshIndex = (hudRefreshIndex + 1) % HUD_REFRESH_TICKS.length; refreshTicks = 0; }
    public static boolean isHudShowCounts() { return hudShowCounts; }
    public static void toggleHudShowCounts() { hudShowCounts = !hudShowCounts; }
    public static boolean isHudShowNearest() { return hudShowNearest; }
    public static void toggleHudShowNearest() { hudShowNearest = !hudShowNearest; }

    /** Refreshes the HUD snapshot at most twice per second on the client tick. */
    public static void tick(Minecraft client) {
        if (client.player == null || client.level == null) {
            cachedStorageCount = 0;
            cachedClueCount = 0;
            cachedAdvancedClueCount = 0;
            cachedNearestStorage = null;
            refreshTicks = 0;
            return;
        }
        if (++refreshTicks < getHudRefreshTicks()) {
            return;
        }
        refreshTicks = 0;

        int storageCount = 0;
        int clueCount = 0;
        int advancedClueCount = 0;
        BlockPos nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        BlockPos playerPos = client.player.blockPosition();

        for (BlockEspScanner.Highlight highlight : BlockEspScanner.getHighlights()) {
            String id = BuiltInRegistries.BLOCK.getKey(highlight.block()).toString();
            if (STORAGE_IDS.contains(id)) {
                storageCount++;
                if (client.level.hasChunkAt(highlight.position())) {
                    double distance = playerPos.distSqr(highlight.position());
                    if (distance < nearestDistance) {
                        nearestDistance = distance;
                        nearest = highlight.position();
                    }
                }
            }
            if (BASE_CLUE_IDS.contains(id)) {
                clueCount++;
            }
            if (ADVANCED_CLUE_IDS.contains(id)) {
                advancedClueCount++;
            }
        }

        cachedStorageCount = storageCount;
        cachedClueCount = clueCount;
        cachedAdvancedClueCount = advancedClueCount;
        cachedNearestStorage = nearest;
    }

    public static int getStorageCount() {
        return cachedStorageCount;
    }

    public static int getBaseClueCount() {
        return cachedClueCount;
    }

    public static int getAdvancedBaseClueCount() {
        return cachedAdvancedClueCount;
    }

    private static int countHighlights(Set<String> ids) {
        int count = 0;
        for (BlockEspScanner.Highlight highlight : BlockEspScanner.getHighlights()) {
            String id = BuiltInRegistries.BLOCK.getKey(highlight.block()).toString();
            if (ids.contains(id)) {
                count++;
            }
        }
        return count;
    }

    public static BlockPos getNearestStorage() {
        return cachedNearestStorage;
    }

    public static List<String> getStorageIds() {
        return STORAGE_IDS.stream().sorted().toList();
    }

    public static List<String> getBaseClueIds() {
        return BASE_CLUE_IDS.stream().sorted().toList();
    }

    public static List<String> getAdvancedClueIds() {
        return ADVANCED_CLUE_IDS.stream().sorted().toList();
    }
}
