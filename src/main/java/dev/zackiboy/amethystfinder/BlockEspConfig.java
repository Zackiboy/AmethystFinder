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

    static {
        load();
    }

    private BlockEspConfig() {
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
        save();
    }

    public static synchronized void setColor(String id, int argb) {
        COLORS.put(id, argb);
        save();
    }

    /** A compact snapshot used by the incremental loaded-chunk scanner. */
    public static synchronized Map<Block, Integer> enabledBlocks() {
        Map<Block, Integer> result = new HashMap<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            String id = BuiltInRegistries.BLOCK.getKey(block).toString();
            if (ENABLED.contains(id)) {
                result.put(block, COLORS.getOrDefault(id, DEFAULT_COLOR));
            }
        }
        return result;
    }

    private static synchronized void load() {
        if (!Files.exists(FILE)) {
            return;
        }

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(FILE)) {
            properties.load(input);
            for (String name : properties.stringPropertyNames()) {
                if (!name.startsWith("block.")) {
                    continue;
                }

                String id = name.substring("block.".length());
                String value = properties.getProperty(name, "").trim();
                if (value.startsWith("#")) {
                    value = value.substring(1);
                }

                try {
                    int color = (int) Long.parseLong(value, 16);
                    COLORS.put(id, color);
                    ENABLED.add(id);
                } catch (NumberFormatException ignored) {
                    // Ignore malformed entries and keep the rest of the config.
                }
            }
        } catch (IOException exception) {
            System.err.println("[AmethystFinder] Could not read Block ESP config: "
                    + exception.getMessage());
        }
    }

    private static synchronized void save() {
        Properties properties = new Properties();
        for (String id : ENABLED) {
            properties.setProperty("block." + id,
                    String.format("%08X", COLORS.getOrDefault(id, DEFAULT_COLOR)));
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
