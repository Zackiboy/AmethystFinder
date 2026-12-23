package dev.zackiboy.amethystfinder;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/** Per-sound selection for the client-side sound finder. */
public final class SoundFinderConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("amethystfinder-sounds.properties");
    private static final Map<String, Boolean> OVERRIDES = new HashMap<>();
    private static final List<String> SOUND_IDS = loadSoundIds();
    private static Integer cachedEnabledCount;
    private static boolean moduleEnabled = true;
    private static final int[] MARKER_COLOURS = {
            0xFF3CD7FF, 0xFFFFB454, 0xFFB46BFF, 0xFF67E6A2, 0xFFFF6688, 0xFFFFFFFF
    };
    private static final int[] LIFETIMES_SECONDS = {5, 10, 15, 30, 60};
    private static final int[] RENDER_RANGES = {64, 96, 128, 160, 192, 256};
    private static int markerColourIndex;
    private static int markerLifetimeIndex = 2;
    private static int renderRangeIndex = 2;

    static {
        load();
    }

    private SoundFinderConfig() {
    }

    public static synchronized boolean isModuleEnabled() {
        return moduleEnabled;
    }

    public static synchronized void toggleModuleEnabled() {
        moduleEnabled = !moduleEnabled;
        save();
        if (!moduleEnabled) SoundFinderTracker.clear();
    }

    public static List<String> getSoundIds() {
        return SOUND_IDS;
    }

    public static synchronized int getMarkerColor() {
        return MARKER_COLOURS[Math.floorMod(markerColourIndex, MARKER_COLOURS.length)];
    }

    public static synchronized void cycleMarkerColour() {
        markerColourIndex = (markerColourIndex + 1) % MARKER_COLOURS.length;
        save();
    }

    public static synchronized int getMarkerLifetimeSeconds() {
        return LIFETIMES_SECONDS[Math.floorMod(markerLifetimeIndex, LIFETIMES_SECONDS.length)];
    }

    public static synchronized long getMarkerLifetimeMillis() {
        return getMarkerLifetimeSeconds() * 1000L;
    }

    public static synchronized void cycleMarkerLifetime() {
        markerLifetimeIndex = (markerLifetimeIndex + 1) % LIFETIMES_SECONDS.length;
        save();
    }

    public static synchronized int getMaxRenderDistance() {
        return RENDER_RANGES[Math.floorMod(renderRangeIndex, RENDER_RANGES.length)];
    }

    public static synchronized void cycleMaxRenderDistance() {
        renderRangeIndex = (renderRangeIndex + 1) % RENDER_RANGES.length;
        save();
    }

    private static List<String> loadSoundIds() {
        List<String> ids = new ArrayList<>();
        for (SoundEvent sound : BuiltInRegistries.SOUND_EVENT) {
            ids.add(BuiltInRegistries.SOUND_EVENT.getKey(sound).toString());
        }
        ids.sort(Comparator.naturalOrder());
        return List.copyOf(ids);
    }

    public static synchronized int getEnabledCount() {
        if (cachedEnabledCount == null) {
            int count = 0;
            for (String id : SOUND_IDS) {
                if (OVERRIDES.getOrDefault(id, isRecommendedDefault(id))) {
                    count++;
                }
            }
            cachedEnabledCount = count;
        }
        return cachedEnabledCount;
    }

    public static synchronized boolean isEnabled(String id) {
        return OVERRIDES.getOrDefault(id, isRecommendedDefault(id));
    }

    public static synchronized void setEnabled(String id, boolean enabled) {
        OVERRIDES.put(id, enabled);
        cachedEnabledCount = null;
        save();
    }

    public static synchronized void setAll(boolean enabled) {
        for (String id : SOUND_IDS) {
            OVERRIDES.put(id, enabled);
        }
        cachedEnabledCount = null;
        save();
    }

    public static synchronized void applyPreset(Preset preset) {
        for (String id : SOUND_IDS) {
            OVERRIDES.put(id, preset.matches(id));
        }
        cachedEnabledCount = null;
        save();
    }

    private static boolean isRecommendedDefault(String id) {
        String path = pathOf(id);
        return path.startsWith("block.note_block.")
                || containsAny(path, "chest", "barrel", "shulker_box", "door", "trapdoor",
                        "fence_gate", "lever", "button", "pressure_plate", "lectern",
                        "dispenser", "dropper", "hopper", "crafter", "bell");
    }

    private static boolean containsAny(String path, String... tokens) {
        for (String token : tokens) {
            if (path.contains(token)) {
                return true;
            }
        }
        return false;
    }

    private static String pathOf(String id) {
        int separator = id.indexOf(':');
        return separator >= 0 ? id.substring(separator + 1).toLowerCase(Locale.ROOT)
                : id.toLowerCase(Locale.ROOT);
    }

    private static synchronized void load() {
        if (!Files.exists(FILE)) {
            return;
        }

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(FILE)) {
            properties.load(input);
            moduleEnabled = Boolean.parseBoolean(properties.getProperty("moduleEnabled", "true"));
            for (String key : properties.stringPropertyNames()) {
                if (key.startsWith("sound.")) {
                    OVERRIDES.put(key.substring("sound.".length()),
                            Boolean.parseBoolean(properties.getProperty(key)));
                }
            }
            markerColourIndex = Integer.parseInt(properties.getProperty("markerColour", "0"));
            markerLifetimeIndex = Integer.parseInt(properties.getProperty("markerLifetime", "2"));
            renderRangeIndex = Integer.parseInt(properties.getProperty("renderRange", "2"));
        } catch (IOException exception) {
            System.err.println("[AmethystFinder] Could not load sound settings: "
                    + exception.getMessage());
        }
    }

    private static synchronized void save() {
        Properties properties = new Properties();
        properties.setProperty("moduleEnabled", Boolean.toString(moduleEnabled));
        for (Map.Entry<String, Boolean> entry : OVERRIDES.entrySet()) {
            properties.setProperty("sound." + entry.getKey(), entry.getValue().toString());
        }
        properties.setProperty("markerColour", Integer.toString(markerColourIndex));
        properties.setProperty("markerLifetime", Integer.toString(markerLifetimeIndex));
        properties.setProperty("renderRange", Integer.toString(renderRangeIndex));

        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream output = Files.newOutputStream(FILE)) {
                properties.store(output, "AmethystFinder selected sound events");
            }
        } catch (IOException exception) {
            System.err.println("[AmethystFinder] Could not save sound settings: "
                    + exception.getMessage());
        }
    }

    public enum Preset {
        NOTE_BLOCKS {
            @Override
            boolean matches(String id) {
                return pathOf(id).startsWith("block.note_block.");
            }
        },
        CONTAINERS {
            @Override
            boolean matches(String id) {
                return containsAny(pathOf(id), "chest", "barrel", "shulker_box");
            }
        },
        INTERACTABLES {
            @Override
            boolean matches(String id) {
                return isInteractable(pathOf(id));
            }
        };

        abstract boolean matches(String id);

        private static boolean isInteractable(String path) {
            return path.startsWith("block.note_block.")
                    || containsAny(path, "chest", "barrel", "shulker_box", "door", "trapdoor",
                            "fence_gate", "lever", "button", "pressure_plate", "lectern",
                            "dispenser", "dropper", "hopper", "crafter", "bell")
                    || path.endsWith(".open")
                    || path.endsWith(".close")
                    || path.endsWith(".click")
                    || path.endsWith(".click_on")
                    || path.endsWith(".click_off");
        }
    }
}
