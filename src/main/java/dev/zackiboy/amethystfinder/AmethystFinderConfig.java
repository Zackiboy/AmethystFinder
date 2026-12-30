package dev.zackiboy.amethystfinder;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;

/** Saved user options for AmethystFinder features. */
public final class AmethystFinderConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("amethystfinder.properties");
    private static boolean enabled = true;
    private static boolean markersVisible = true;
    private static boolean autoTotemEnabled;
    private static int autoTotemDelayTicks;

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

    public static synchronized boolean isAutoTotemEnabled() {
        return autoTotemEnabled;
    }

    public static synchronized int getAutoTotemDelayTicks() {
        return autoTotemDelayTicks;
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

    public static synchronized void setAutoTotemEnabled(boolean value) {
        autoTotemEnabled = value;
        save();
    }

    public static synchronized void setAutoTotemDelayTicks(int value) {
        autoTotemDelayTicks = Math.max(0, Math.min(10, value));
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
            autoTotemEnabled = Boolean.parseBoolean(properties.getProperty("autoTotemEnabled", "false"));
            try {
                autoTotemDelayTicks = Math.max(0, Math.min(10,
                        Integer.parseInt(properties.getProperty("autoTotemDelayTicks", "0"))));
            } catch (NumberFormatException ignored) {
                autoTotemDelayTicks = 0;
            }
        } catch (IOException exception) {
            System.err.println("[AmethystFinder] Could not load settings: " + exception.getMessage());
        }
    }

    private static synchronized void save() {
        Properties properties = new Properties();
        properties.setProperty("enabled", Boolean.toString(enabled));
        properties.setProperty("markersVisible", Boolean.toString(markersVisible));
        properties.setProperty("autoTotemEnabled", Boolean.toString(autoTotemEnabled));
        properties.setProperty("autoTotemDelayTicks", Integer.toString(autoTotemDelayTicks));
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
