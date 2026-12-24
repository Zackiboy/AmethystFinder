package dev.zackiboy.amethystfinder;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/** Persistent per-block enable flags and ARGB highlight colours. */
public final class BlockEspConfig {
    public static final int DEFAULT_COLOR = 0xFFFF55CC;
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("amethystfinder-block-esp.properties");
    private static final Map<String, Integer> COLORS = new HashMap<>();
    private static final Set<String> ENABLED = new HashSet<>();
    private static boolean moduleEnabled = true;
    private static int renderModeIndex;
    private static volatile Map<Block, Integer> ENABLED_BLOCKS = Map.of();

    static {
        load();
        rebuildEnabledBlocks();
    }

    private BlockEspConfig() {
    }

    public static synchronized boolean isModuleEnabled() {
        return moduleEnabled;
    }

    public static synchronized boolean isFullMode() {
        return Math.floorMod(renderModeIndex, 2) == 1;
    }

    public static synchronized String getRenderModeLabel() {
        return isFullMode() ? "Full" : "Outline";
    }

    public static synchronized void cycleRenderMode() {
        renderModeIndex = (renderModeIndex + 1) % 2;
        save();
    }

    public static synchronized void toggleModuleEnabled() {
        moduleEnabled = !moduleEnabled;
        rebuildEnabledBlocks();
        save();
        if (moduleEnabled) {
            BlockEspScanner.rescanLoadedChunks();
        } else {
            BlockEspScanner.clearHighlights();
        }
    }

    public static synchronized boolean isEnabled(String id) {
        return ENABLED.contains(id);
    }

    public static synchronized int getColor(String id) {
        return COLORS.getOrDefault(id, DEFAULT_COLOR);
    }

    public static synchronized void setEnabled(String id, boolean enabled) {
        if (enabled) {
            ENABLED.add(id);
            COLORS.putIfAbsent(id, DEFAULT_COLOR);
        } else {
            ENABLED.remove(id);
        }
        rebuildEnabledBlocks();
        save();
    }

    public static synchronized void setColor(String id, int argb) {
        COLORS.put(id, argb);
        rebuildEnabledBlocks();
        save();
    }

    /** Batch-updates block flags and persists once, used by finder presets. */
    public static synchronized void setEnabledForIds(Set<String> ids, boolean enabled) {
        for (String id : ids) {
            if (enabled) {
                ENABLED.add(id);
                COLORS.putIfAbsent(id, DEFAULT_COLOR);
            } else {
                ENABLED.remove(id);
            }
        }
        rebuildEnabledBlocks();
        save();
    }

    /** Batch-updates colours for a group of registered block IDs. */
    public static synchronized void setColorForIds(Set<String> ids, int argb) {
        for (String id : ids) {
            COLORS.put(id, argb);
        }
        rebuildEnabledBlocks();
        save();
    }

    /** Immutable cached snapshot used by the incremental loaded-chunk scanner. */
    public static Map<Block, Integer> enabledBlocks() {
        return ENABLED_BLOCKS;
    }

    private static synchronized void rebuildEnabledBlocks() {
        if (!moduleEnabled) {
            ENABLED_BLOCKS = Map.of();
            return;
        }
        Map<Block, Integer> result = new HashMap<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            String id = BuiltInRegistries.BLOCK.getKey(block).toString();
            if (ENABLED.contains(id)) {
                result.put(block, COLORS.getOrDefault(id, DEFAULT_COLOR));
            }
        }
        ENABLED_BLOCKS = Map.copyOf(result);
    }

    private static synchronized void load() {
        if (!Files.exists(FILE)) {
            return;
        }

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(FILE)) {
            properties.load(input);
            moduleEnabled = Boolean.parseBoolean(properties.getProperty("moduleEnabled", "true"));
            renderModeIndex = Integer.parseInt(properties.getProperty("renderMode", "0"));
            for (String name : properties.stringPropertyNames()) {
                if (name.startsWith("color.")) {
                    String id = name.substring("color.".length());
                    String value = properties.getProperty(name, "").trim().replace("#", "");
                    try {
                        COLORS.put(id, (int) Long.parseLong(value, 16));
                    } catch (NumberFormatException ignored) {
                        // Ignore malformed colours and keep loading the other settings.
                    }
                } else if (name.startsWith("enabled.")) {
                    String id = name.substring("enabled.".length());
                    if (Boolean.parseBoolean(properties.getProperty(name))) {
                        ENABLED.add(id);
                    }
                } else if (name.startsWith("block.")) {
                    // Read the earlier config format for users upgrading from the first ESP preview.
                    String id = name.substring("block.".length());
                    String value = properties.getProperty(name, "").trim().replace("#", "");
                    try {
                        COLORS.put(id, (int) Long.parseLong(value, 16));
                        ENABLED.add(id);
                    } catch (NumberFormatException ignored) {
                        // Ignore malformed legacy entries.
                    }
                }
            }
        } catch (IOException exception) {
            System.err.println("[AmethystFinder] Could not read Block ESP config: "
                    + exception.getMessage());
        }
    }

    private static synchronized void save() {
        Properties properties = new Properties();
        properties.setProperty("moduleEnabled", Boolean.toString(moduleEnabled));
        properties.setProperty("renderMode", Integer.toString(renderModeIndex));
        for (Map.Entry<String, Integer> entry : COLORS.entrySet()) {
            properties.setProperty("color." + entry.getKey(),
                    String.format("%08X", entry.getValue()));
        }
        for (String id : ENABLED) {
            properties.setProperty("enabled." + id, "true");
        }

        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream output = Files.newOutputStream(FILE)) {
                properties.store(output, "AmethystFinder Block ESP (ARGB hex colours)");
            }
        } catch (IOException exception) {
            System.err.println("[AmethystFinder] Could not save Block ESP config: "
                    + exception.getMessage());
        }
    }
}
