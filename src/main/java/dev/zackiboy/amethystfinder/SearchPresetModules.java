package dev.zackiboy.amethystfinder;

import java.util.Set;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/**
 * Quick search presets backed by the existing loaded-chunk Block ESP scanner.
 * These presets only inspect chunks already loaded by the client.
 */
public final class SearchPresetModules {
    public static final int LIGHT_FINDER_COLOR = 0xFFFFD36B;
    private static final String ANCIENT_DEBRIS = "minecraft:ancient_debris";
    private static final Set<String> LIGHT_BLOCKS = Set.of(
            "minecraft:torch",
            "minecraft:wall_torch",
            "minecraft:soul_torch",
            "minecraft:soul_wall_torch",
            "minecraft:redstone_torch",
            "minecraft:redstone_wall_torch",
            "minecraft:lantern",
            "minecraft:soul_lantern",
            "minecraft:glowstone",
            "minecraft:sea_lantern",
            "minecraft:shroomlight",
            "minecraft:jack_o_lantern",
            "minecraft:ochre_froglight",
            "minecraft:verdant_froglight",
            "minecraft:pearlescent_froglight",
            "minecraft:redstone_lamp",
            "minecraft:campfire",
            "minecraft:soul_campfire"
    );

    private SearchPresetModules() {}

    public static boolean isNetheriteFinderEnabled() {
        return BlockEspConfig.isModuleEnabled() && BlockEspConfig.isEnabled(ANCIENT_DEBRIS);
    }

    public static void toggleNetheriteFinder() {
        boolean enable = !isNetheriteFinderEnabled();
        enableBlockEspWhenNeeded(enable);
        BlockEspConfig.setColor(ANCIENT_DEBRIS, 0xFFFFA34D);
        BlockEspConfig.setEnabled(ANCIENT_DEBRIS, enable);
        BlockEspScanner.rescanLoadedChunks();
    }

    public static boolean isLightFinderEnabled() {
        return BlockEspConfig.isModuleEnabled()
                && LIGHT_BLOCKS.stream().allMatch(BlockEspConfig::isEnabled);
    }

    /** True for one of the blocks configured by the Light Finder preset. */
    public static boolean isLightFinderBlock(Block block) {
        return LIGHT_BLOCKS.contains(BuiltInRegistries.BLOCK.getKey(block).toString());
    }

    public static void toggleLightFinder() {
        boolean enable = !isLightFinderEnabled();
        enableBlockEspWhenNeeded(enable);
        BlockEspConfig.setEnabledForIds(LIGHT_BLOCKS, enable);
        if (enable) {
            BlockEspConfig.setColorForIds(LIGHT_BLOCKS, 0xFFFFD36B);
        }
        BlockEspScanner.rescanLoadedChunks();
    }

    private static void enableBlockEspWhenNeeded(boolean enabled) {
        if (enabled && !BlockEspConfig.isModuleEnabled()) {
            BlockEspConfig.toggleModuleEnabled();
        }
    }
}
