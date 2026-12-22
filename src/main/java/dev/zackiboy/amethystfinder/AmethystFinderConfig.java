package dev.zackiboy.amethystfinder;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;

/** Saved user options for the Amethyst Finder feature. */
public final class AmethystFinderConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("amethystfinder.properties");
    private static boolean enabled = true;
    private static boolean markersVisible = true;

    static {
        load();
    }

    private AmethystFinderConfig() {
    }

    public static synchronized boolean isEnabled() {
        return enabled;
    }

    public static synchronized boolean areMarkersVisible() {
        return markersVisible;
    }

    public static synchronized void setEnabled(boolean value) {
        if (enabled != value) {
            enabled = value;
            save();
            AmethystChunkScanner.rescanLoadedChunks();
        }
    }

    public static synchronized void setMarkersVisible(boolean value) {
        markersVisible = value;
        save();
    }

    private static synchronized void load() {
        if (!Files.exists(FILE)) {
            return;
        }

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(FILE)) {
            properties.load(input);
            enabled = Boolean.parseBoolean(properties.getProperty("enabled", "true"));
            markersVisible = Boolean.parseBoolean(properties.getProperty("markersVisible", "true"));
        } catch (IOException exception) {
            System.err.println("[AmethystFinder] Could not load settings: " + exception.getMessage());
        }
    }

    private static synchronized void save() {
        Properties properties = new Properties();
        properties.setProperty("enabled", Boolean.toString(enabled));
        properties.setProperty("markersVisible", Boolean.toString(markersVisible));
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream output = Files.newOutputStream(FILE)) {
                properties.store(output, "AmethystFinder settings");
            }
        } catch (IOException exception) {
            System.err.println("[AmethystFinder] Could not save settings: " + exception.getMessage());
        }
    }
}
