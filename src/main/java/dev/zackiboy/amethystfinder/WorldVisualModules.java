package dev.zackiboy.amethystfinder;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;

/**
 * Client-side colour presets for the world sky and skylight.
 * These values are applied through Minecraft's environment-attribute probe,
 * so the normal sky, fog and lightmap render paths remain in use.
 */
public final class WorldVisualModules {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("shadow-client-world-visuals.properties");

    private record SkyPreset(String name, int skyColor, int fogColor) {}
    private record LightingPreset(String name, int skyLightColor) {}

    private static final SkyPreset[] SKY_PRESETS = {
            new SkyPreset("Purple", 0x8064C9, 0xA18AD8),
            new SkyPreset("Sunset", 0xF18A62, 0xEFA27E),
            new SkyPreset("Arctic", 0x8FC9F5, 0xB9DDF5),
            new SkyPreset("Midnight", 0x18254E, 0x27365F),
            new SkyPreset("Emerald", 0x38A987, 0x71C5A4),
            new SkyPreset("Rose", 0xD77DA7, 0xE6A6C4)
    };

    private static final LightingPreset[] LIGHTING_PRESETS = {
            new LightingPreset("Warm", 0xFFE0B5),
            new LightingPreset("Cool", 0xB9D9FF),
            new LightingPreset("Rose", 0xFFD0E4),
            new LightingPreset("Emerald", 0xC2F5D9),
            new LightingPreset("Golden", 0xFFE4A3),
            new LightingPreset("Neutral", 0xFFFFFF)
    };

    private static boolean skyEnabled;
    private static boolean lightingEnabled;
    private static int skyPresetIndex;
    private static int lightingPresetIndex;

    static {
        load();
    }

    private WorldVisualModules() {}

    public static synchronized boolean isSkyEnabled() {
        return skyEnabled;
    }

    public static synchronized boolean isLightingEnabled() {
        return lightingEnabled;
    }

    public static synchronized String getSkyPresetName() {
        return SKY_PRESETS[Math.floorMod(skyPresetIndex, SKY_PRESETS.length)].name();
    }

    public static synchronized String getLightingPresetName() {
        return LIGHTING_PRESETS[Math.floorMod(lightingPresetIndex, LIGHTING_PRESETS.length)].name();
    }

    public static synchronized void toggleSky() {
        skyEnabled = !skyEnabled;
        save();
    }

    public static synchronized void toggleLighting() {
        lightingEnabled = !lightingEnabled;
        save();
    }

    public static synchronized void cycleSkyPreset() {
        skyPresetIndex = (skyPresetIndex + 1) % SKY_PRESETS.length;
        save();
    }

    public static synchronized void cycleLightingPreset() {
        lightingPresetIndex = (lightingPresetIndex + 1) % LIGHTING_PRESETS.length;
        save();
    }

    /**
     * Returns a local override for supported visual attributes, or null to let
     * Minecraft use the world's normal environment value.
     */
    public static synchronized Object override(EnvironmentAttribute<?> attribute) {
        if (skyEnabled) {
            SkyPreset preset = SKY_PRESETS[Math.floorMod(skyPresetIndex, SKY_PRESETS.length)];
            if (attribute == EnvironmentAttributes.SKY_COLOR_VISUAL) {
                return preset.skyColor();
            }
            if (attribute == EnvironmentAttributes.FOG_COLOR_VISUAL) {
                return preset.fogColor();
            }
        }

        if (lightingEnabled && attribute == EnvironmentAttributes.SKY_LIGHT_COLOR_VISUAL) {
            return LIGHTING_PRESETS[Math.floorMod(lightingPresetIndex, LIGHTING_PRESETS.length)]
                    .skyLightColor();
        }
        return null;
    }

    private static synchronized void load() {
        if (!Files.exists(FILE)) return;
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(FILE)) {
            properties.load(input);
            skyEnabled = Boolean.parseBoolean(properties.getProperty("skyEnabled", "false"));
            lightingEnabled = Boolean.parseBoolean(properties.getProperty("lightingEnabled", "false"));
            skyPresetIndex = parseIndex(properties.getProperty("skyPreset"), SKY_PRESETS.length);
            lightingPresetIndex = parseIndex(properties.getProperty("lightingPreset"), LIGHTING_PRESETS.length);
        } catch (IOException exception) {
            System.err.println("[Shadow Client] Could not load world visual settings: "
                    + exception.getMessage());
        }
    }

    private static int parseIndex(String value, int length) {
        try {
            return Math.floorMod(Integer.parseInt(value == null ? "0" : value), length);
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    private static synchronized void save() {
        Properties properties = new Properties();
        properties.setProperty("skyEnabled", Boolean.toString(skyEnabled));
        properties.setProperty("lightingEnabled", Boolean.toString(lightingEnabled));
        properties.setProperty("skyPreset", Integer.toString(skyPresetIndex));
        properties.setProperty("lightingPreset", Integer.toString(lightingPresetIndex));
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream output = Files.newOutputStream(FILE)) {
                properties.store(output, "Shadow Client custom sky and lighting settings");
            }
        } catch (IOException exception) {
            System.err.println("[Shadow Client] Could not save world visual settings: "
                    + exception.getMessage());
        }
    }
}
