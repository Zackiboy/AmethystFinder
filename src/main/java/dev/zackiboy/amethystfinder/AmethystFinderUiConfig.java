package dev.zackiboy.amethystfinder;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;

/** User interface preferences saved independently from the scanner settings. */
public final class AmethystFinderUiConfig {
    public record Theme(String name, int background, int panel, int accent,
                        int accentSecondary, int text, int muted) {}

    private static final Theme[] THEMES = {
            new Theme("Amethyst", 0xFF100D1C, 0xE51C1730, 0xFFFF70D2, 0xFF8A63FF, 0xFFF7F0FF, 0xFFB8AFCB),
            new Theme("Ocean",    0xFF081725, 0xE5122B42, 0xFF45D6F5, 0xFF397BFF, 0xFFEAF8FF, 0xFF9CB9CC),
            new Theme("Emerald",  0xFF0B1B17, 0xE5163028, 0xFF5AF0A6, 0xFF22A77A, 0xFFEFFFF6, 0xFFA1C5B2),
            new Theme("Sunset",   0xFF21110F, 0xE536201C, 0xFFFFB05C, 0xFFFF5B75, 0xFFFFF2E8, 0xFFD2B5A6),
            new Theme("Ice",      0xFF111827, 0xE5223145, 0xFFB3E5FF, 0xFF668EFF, 0xFFF2F8FF, 0xFFABBBD2),
            new Theme("Mono",     0xFF111111, 0xE5262626, 0xFFFFFFFF, 0xFF929292, 0xFFFFFFFF, 0xFFB0B0B0)
    };

    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("amethystfinder-ui.properties");
    private static int themeIndex;
    private static boolean minimapEnabled;
    private static boolean minimapShowEntities = true;

    static {
        load();
    }

    private AmethystFinderUiConfig() {}

    public static synchronized Theme theme() {
        return THEMES[Math.floorMod(themeIndex, THEMES.length)];
    }

    public static synchronized void cycleTheme() {
        themeIndex = (themeIndex + 1) % THEMES.length;
        save();
    }

    public static synchronized boolean isMinimapEnabled() {
        return minimapEnabled;
    }

    public static synchronized void toggleMinimap() {
        minimapEnabled = !minimapEnabled;
        save();
    }

    public static synchronized boolean isMinimapShowEntities() {
        return minimapShowEntities;
    }

    public static synchronized void toggleMinimapShowEntities() {
        minimapShowEntities = !minimapShowEntities;
        save();
    }

    private static synchronized void load() {
        if (!Files.exists(FILE)) return;
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(FILE)) {
            properties.load(input);
            themeIndex = Integer.parseInt(properties.getProperty("theme", "0"));
            minimapEnabled = Boolean.parseBoolean(properties.getProperty("minimap", "false"));
            minimapShowEntities = Boolean.parseBoolean(properties.getProperty("minimapEntities", "true"));
        } catch (IOException | NumberFormatException exception) {
            System.err.println("[AmethystFinder] Could not load UI settings: " + exception.getMessage());
        }
    }

    private static synchronized void save() {
        Properties properties = new Properties();
        properties.setProperty("theme", Integer.toString(themeIndex));
        properties.setProperty("minimap", Boolean.toString(minimapEnabled));
        properties.setProperty("minimapEntities", Boolean.toString(minimapShowEntities));
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream output = Files.newOutputStream(FILE)) {
                properties.store(output, "AmethystFinder UI settings");
            }
        } catch (IOException exception) {
            System.err.println("[AmethystFinder] Could not save UI settings: " + exception.getMessage());
        }
    }
}
