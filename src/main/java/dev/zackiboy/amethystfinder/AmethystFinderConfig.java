package dev.zackiboy.amethystfinder;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Saved options for amethyst growth-stage scanning and the shadow marker. */
public final class AmethystFinderConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("amethystfinder.properties");
    private static final int[] FULL_RESCAN_TICKS = {200, 400, 600, 1200, 2400};
    private static int fullRescanIntervalIndex = 3;
    private static final float[] MARKER_RADII = {5.0f, 6.0f, 7.35f, 9.0f, 11.0f};
    private static int markerRadiusIndex = 2;
    private static final int[] MARKER_COLOURS = {
            0xFFFF55CC, 0xFFB46BFF, 0xFF55CFFF, 0xFF67E6A2, 0xFFFFB454, 0xFFFFFFFF
    };
    private static boolean enabled = true;
    private static boolean markersVisible = true;
    private static boolean fullyGrownEnabled = true;
    private static boolean largeBudEnabled;
    private static boolean mediumBudEnabled;
    private static boolean smallBudEnabled;
    private static int markerColourIndex;

    static { load(); }
    private AmethystFinderConfig() {}

    public static synchronized boolean isEnabled() { return enabled; }
    public static synchronized boolean areMarkersVisible() { return markersVisible; }
    public static synchronized boolean isFullyGrownEnabled() { return fullyGrownEnabled; }
    public static synchronized boolean isLargeBudEnabled() { return largeBudEnabled; }
    public static synchronized boolean isMediumBudEnabled() { return mediumBudEnabled; }
    public static synchronized boolean isSmallBudEnabled() { return smallBudEnabled; }
    public static synchronized int getFullRescanIntervalTicks() {
        return FULL_RESCAN_TICKS[Math.floorMod(fullRescanIntervalIndex, FULL_RESCAN_TICKS.length)];
    }
    public static synchronized void cycleFullRescanInterval() {
        fullRescanIntervalIndex = (fullRescanIntervalIndex + 1) % FULL_RESCAN_TICKS.length;
        save();
    }

    public static synchronized float getMarkerRadius() { return MARKER_RADII[Math.floorMod(markerRadiusIndex, MARKER_RADII.length)]; }
    public static synchronized void cycleMarkerRadius() { markerRadiusIndex = (markerRadiusIndex + 1) % MARKER_RADII.length; save(); }

    public static synchronized int getMarkerColor() {
        return MARKER_COLOURS[Math.floorMod(markerColourIndex, MARKER_COLOURS.length)];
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

    public static synchronized void toggleFullyGrown() { fullyGrownEnabled = !fullyGrownEnabled; changed(); }
    public static synchronized void toggleLargeBud() { largeBudEnabled = !largeBudEnabled; changed(); }
    public static synchronized void toggleMediumBud() { mediumBudEnabled = !mediumBudEnabled; changed(); }
    public static synchronized void toggleSmallBud() { smallBudEnabled = !smallBudEnabled; changed(); }

    public static synchronized void cycleMarkerColor() {
        markerColourIndex = (markerColourIndex + 1) % MARKER_COLOURS.length;
        save();
    }

    public static synchronized boolean matches(BlockState state) {
        return (fullyGrownEnabled && state.is(Blocks.AMETHYST_CLUSTER))
                || (largeBudEnabled && state.is(Blocks.LARGE_AMETHYST_BUD))
                || (mediumBudEnabled && state.is(Blocks.MEDIUM_AMETHYST_BUD))
                || (smallBudEnabled && state.is(Blocks.SMALL_AMETHYST_BUD));
    }

    private static void changed() {
        save();
        AmethystChunkScanner.rescanLoadedChunks();
    }

    private static synchronized void load() {
        if (!Files.exists(FILE)) return;
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(FILE)) {
            properties.load(input);
            enabled = Boolean.parseBoolean(properties.getProperty("enabled", "true"));
            markersVisible = Boolean.parseBoolean(properties.getProperty("markersVisible", "true"));
            fullyGrownEnabled = Boolean.parseBoolean(properties.getProperty("fullyGrown", "true"));
            largeBudEnabled = Boolean.parseBoolean(properties.getProperty("largeBud", "false"));
            mediumBudEnabled = Boolean.parseBoolean(properties.getProperty("mediumBud", "false"));
            smallBudEnabled = Boolean.parseBoolean(properties.getProperty("smallBud", "false"));
            markerColourIndex = Integer.parseInt(properties.getProperty("markerColour", "0"));
            fullRescanIntervalIndex = Integer.parseInt(properties.getProperty("fullRescanInterval", "3"));
            markerRadiusIndex = Integer.parseInt(properties.getProperty("markerRadius", "2"));
        } catch (IOException | NumberFormatException exception) {
            System.err.println("[Shadow Client] Could not load Amethyst settings: " + exception.getMessage());
        }
    }

    private static synchronized void save() {
        Properties properties = new Properties();
        properties.setProperty("enabled", Boolean.toString(enabled));
        properties.setProperty("markersVisible", Boolean.toString(markersVisible));
        properties.setProperty("fullyGrown", Boolean.toString(fullyGrownEnabled));
        properties.setProperty("largeBud", Boolean.toString(largeBudEnabled));
        properties.setProperty("mediumBud", Boolean.toString(mediumBudEnabled));
        properties.setProperty("smallBud", Boolean.toString(smallBudEnabled));
        properties.setProperty("markerColour", Integer.toString(markerColourIndex));
        properties.setProperty("fullRescanInterval", Integer.toString(fullRescanIntervalIndex));
        properties.setProperty("markerRadius", Integer.toString(markerRadiusIndex));
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream output = Files.newOutputStream(FILE)) {
                properties.store(output, "Shadow Client Amethyst Finder settings");
            }
        } catch (IOException exception) {
            System.err.println("[Shadow Client] Could not save Amethyst settings: " + exception.getMessage());
        }
    }
}
