package dev.zackiboy.amethystfinder;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/** Saved settings for the loaded-chunk container-density finder. */
public final class SusChunkFinderConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("shadow-client-sus-chunk.properties");
    private static final int[] THRESHOLDS = {1, 2, 3, 4, 5, 8, 10, 15, 20, 30};
    private static final int[] RESCAN_INTERVAL_TICKS = {200, 400, 600, 1200, 2400};
    private static final int[] COLOURS = {
            0xFFFF526A, 0xFFFFA94D, 0xFFB46BFF, 0xFF55D7FF, 0xFF68E5A2, 0xFFFFFFFF
    };
    private static boolean enabled;
    private static int thresholdIndex = 5;
    private static boolean chests = true;
    private static boolean barrels = true;
    private static boolean hoppers = true;
    private static boolean shulkers = true;
    private static boolean enderChests = true;
    private static int colourIndex;
    private static int rescanIntervalIndex = 3;
    private static boolean dispensers;
    private static boolean droppers;

    static { load(); }
    private SusChunkFinderConfig() {}

    public static synchronized boolean isEnabled() { return enabled; }
    public static synchronized int getMinimumCount() {
        return THRESHOLDS[Math.floorMod(thresholdIndex, THRESHOLDS.length)];
    }
    public static synchronized boolean isChestsEnabled() { return chests; }
    public static synchronized boolean isBarrelsEnabled() { return barrels; }
    public static synchronized boolean isHoppersEnabled() { return hoppers; }
    public static synchronized boolean isShulkersEnabled() { return shulkers; }
    public static synchronized boolean isEnderChestsEnabled() { return enderChests; }
    public static synchronized int getRescanIntervalTicks() {
        return RESCAN_INTERVAL_TICKS[Math.floorMod(rescanIntervalIndex, RESCAN_INTERVAL_TICKS.length)];
    }
    public static synchronized void cycleRescanIntervalTicks() {
        rescanIntervalIndex = (rescanIntervalIndex + 1) % RESCAN_INTERVAL_TICKS.length;
        save();
    }
    public static synchronized boolean isDispensersEnabled() { return dispensers; }
    public static synchronized boolean isDroppersEnabled() { return droppers; }
    public static synchronized void toggleDispensers() { dispensers = !dispensers; changed(); }
    public static synchronized void toggleDroppers() { droppers = !droppers; changed(); }

    public static synchronized int getMarkerColor() {
        return COLOURS[Math.floorMod(colourIndex, COLOURS.length)];
    }

    public static synchronized void setEnabled(boolean value) {
        if (enabled == value) return;
        enabled = value;
        changed();
    }
    public static synchronized void cycleMinimumCount() {
        thresholdIndex = (thresholdIndex + 1) % THRESHOLDS.length;
        changed();
    }
    public static synchronized void toggleChests() { chests = !chests; changed(); }
    public static synchronized void toggleBarrels() { barrels = !barrels; changed(); }
    public static synchronized void toggleHoppers() { hoppers = !hoppers; changed(); }
    public static synchronized void toggleShulkers() { shulkers = !shulkers; changed(); }
    public static synchronized void toggleEnderChests() { enderChests = !enderChests; changed(); }
    public static synchronized void cycleMarkerColour() {
        colourIndex = (colourIndex + 1) % COLOURS.length;
        save();
    }

    public static synchronized boolean isMonitored(Block block) {
        String id = BuiltInRegistries.BLOCK.getKey(block).toString();
        return (chests && (id.equals("minecraft:chest") || id.equals("minecraft:trapped_chest")))
                || (barrels && id.equals("minecraft:barrel"))
                || (hoppers && id.equals("minecraft:hopper"))
                || (shulkers && id.endsWith("_shulker_box"))
                || (enderChests && id.equals("minecraft:ender_chest"))
                || (dispensers && id.equals("minecraft:dispenser"))
                || (droppers && id.equals("minecraft:dropper"));
    }

    private static void changed() {
        save();
        SusChunkScanner.rescanLoadedChunks();
    }
    private static synchronized void load() {
        if (!Files.exists(FILE)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(FILE)) {
            p.load(in);
            enabled = Boolean.parseBoolean(p.getProperty("enabled", "false"));
            thresholdIndex = Integer.parseInt(p.getProperty("threshold", "5"));
            chests = Boolean.parseBoolean(p.getProperty("chests", "true"));
            barrels = Boolean.parseBoolean(p.getProperty("barrels", "true"));
            hoppers = Boolean.parseBoolean(p.getProperty("hoppers", "true"));
            shulkers = Boolean.parseBoolean(p.getProperty("shulkers", "true"));
            enderChests = Boolean.parseBoolean(p.getProperty("enderChests", "true"));
            colourIndex = Integer.parseInt(p.getProperty("colour", "0"));
            rescanIntervalIndex = Integer.parseInt(p.getProperty("rescanInterval", "3"));
            dispensers = Boolean.parseBoolean(p.getProperty("dispensers", "false"));
            droppers = Boolean.parseBoolean(p.getProperty("droppers", "false"));
        } catch (IOException | NumberFormatException exception) {
            System.err.println("[Shadow Client] Could not load Sus Chunk settings: " + exception.getMessage());
        }
    }
    private static synchronized void save() {
        Properties p = new Properties();
        p.setProperty("enabled", Boolean.toString(enabled));
        p.setProperty("threshold", Integer.toString(thresholdIndex));
        p.setProperty("chests", Boolean.toString(chests));
        p.setProperty("barrels", Boolean.toString(barrels));
        p.setProperty("hoppers", Boolean.toString(hoppers));
        p.setProperty("shulkers", Boolean.toString(shulkers));
        p.setProperty("enderChests", Boolean.toString(enderChests));
        p.setProperty("colour", Integer.toString(colourIndex));
        p.setProperty("rescanInterval", Integer.toString(rescanIntervalIndex));
        p.setProperty("dispensers", Boolean.toString(dispensers));
        p.setProperty("droppers", Boolean.toString(droppers));
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream out = Files.newOutputStream(FILE)) {
                p.store(out, "Shadow Client Sus Chunk settings");
            }
        } catch (IOException exception) {
            System.err.println("[Shadow Client] Could not save Sus Chunk settings: " + exception.getMessage());
        }
    }
}
