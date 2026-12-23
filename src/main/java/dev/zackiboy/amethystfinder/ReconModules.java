package dev.zackiboy.amethystfinder;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

/** Client-side reconnaissance toggles, ESP appearance and a session waypoint snapper. */
public final class ReconModules {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("amethystfinder-esp.properties");
    private static final int[] ESP_COLOURS = {
            0xFFFF4D6D, 0xFF35D7FF, 0xFF65E572, 0xFFFFC857, 0xFFB58CFF, 0xFFFFFFFF
    };
    private static final String[] ESP_COLOUR_NAMES = {
            "Red", "Cyan", "Green", "Gold", "Purple", "White"
    };
    private static final String[] STYLE_NAMES = {"Outline", "Full"};
    private static final String[] SELF_LABELS = {"You", "Me", "Self"};

    private static boolean playerEspEnabled;
    private static boolean mobEspEnabled;
    private static boolean mobLabelsEnabled = true;
    private static boolean tracersEnabled;
    private static boolean nameProtectEnabled;
    private static int selfLabelIndex;
    private static int playerColourIndex;
    private static int mobColourIndex = 1;
    private static int playerStyleIndex;
    private static int mobStyleIndex;
    private static int tracerColourIndex = 1;
    private static BlockPos waypoint;

    static { load(); }
    private ReconModules() {}

    public static boolean isPlayerEspEnabled() { return playerEspEnabled; }
    public static void togglePlayerEsp() { playerEspEnabled = !playerEspEnabled; }
    public static boolean isMobEspEnabled() { return mobEspEnabled; }
    public static void toggleMobEsp() { mobEspEnabled = !mobEspEnabled; }
    public static boolean areMobLabelsEnabled() { return mobLabelsEnabled; }
    public static void toggleMobLabels() { mobLabelsEnabled = !mobLabelsEnabled; }
    public static boolean isTracersEnabled() { return tracersEnabled; }
    public static void toggleTracers() { tracersEnabled = !tracersEnabled; }
    public static boolean isNameProtectEnabled() { return nameProtectEnabled; }
    public static String getSelfLabel() { return SELF_LABELS[Math.floorMod(selfLabelIndex, SELF_LABELS.length)]; }
    public static void cycleSelfLabel() { selfLabelIndex = (selfLabelIndex + 1) % SELF_LABELS.length; }
    public static void toggleNameProtect() { nameProtectEnabled = !nameProtectEnabled; }

    public static int getPlayerEspColour() { return ESP_COLOURS[Math.floorMod(playerColourIndex, ESP_COLOURS.length)]; }
    public static String getPlayerEspColourName() { return ESP_COLOUR_NAMES[Math.floorMod(playerColourIndex, ESP_COLOUR_NAMES.length)]; }
    public static void cyclePlayerEspColour() {
        playerColourIndex = (playerColourIndex + 1) % ESP_COLOURS.length;
        save();
    }
    public static int getMobEspColour() { return ESP_COLOURS[Math.floorMod(mobColourIndex, ESP_COLOURS.length)]; }
    public static String getMobEspColourName() { return ESP_COLOUR_NAMES[Math.floorMod(mobColourIndex, ESP_COLOUR_NAMES.length)]; }
    public static void cycleMobEspColour() {
        mobColourIndex = (mobColourIndex + 1) % ESP_COLOURS.length;
        save();
    }
    /** Kept as a compatibility alias for older callers. */
    public static int getEspColour() { return getMobEspColour(); }
    public static String getEspColourName() { return getMobEspColourName(); }
    public static void cycleEspColour() { cycleMobEspColour(); }

    public static boolean isPlayerEspFull() { return Math.floorMod(playerStyleIndex, STYLE_NAMES.length) == 1; }
    public static String getPlayerEspStyleName() { return STYLE_NAMES[Math.floorMod(playerStyleIndex, STYLE_NAMES.length)]; }
    public static void cyclePlayerEspStyle() {
        playerStyleIndex = (playerStyleIndex + 1) % STYLE_NAMES.length;
        save();
    }
    public static boolean isMobEspFull() { return Math.floorMod(mobStyleIndex, STYLE_NAMES.length) == 1; }
    public static String getMobEspStyleName() { return STYLE_NAMES[Math.floorMod(mobStyleIndex, STYLE_NAMES.length)]; }
    public static void cycleMobEspStyle() {
        mobStyleIndex = (mobStyleIndex + 1) % STYLE_NAMES.length;
        save();
    }

    public static int getTracerColour() { return ESP_COLOURS[Math.floorMod(tracerColourIndex, ESP_COLOURS.length)]; }
    public static String getTracerColourName() { return ESP_COLOUR_NAMES[Math.floorMod(tracerColourIndex, ESP_COLOUR_NAMES.length)]; }
    public static void cycleTracerColour() {
        tracerColourIndex = (tracerColourIndex + 1) % ESP_COLOURS.length;
        save();
    }

    public static void saveWaypoint(Minecraft client) {
        if (client.player != null) waypoint = client.player.blockPosition().immutable();
    }
    public static void clearWaypoint() { waypoint = null; }
    public static BlockPos getWaypoint() { return waypoint; }
    public static int getWaypointDistance(Minecraft client) {
        if (waypoint == null || client.player == null) return -1;
        return Math.round((float) Math.sqrt(client.player.blockPosition().distSqr(waypoint)));
    }
    public static String displayName(Player target, Player local) {
        if (nameProtectEnabled && target == local) return getSelfLabel();
        return target.getName().getString();
    }

    private static void load() {
        if (!Files.exists(FILE)) return;
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(FILE)) {
            properties.load(input);
            playerColourIndex = Integer.parseInt(properties.getProperty("playerColour", "0"));
            mobColourIndex = Integer.parseInt(properties.getProperty("mobColour", "1"));
            playerStyleIndex = Integer.parseInt(properties.getProperty("playerStyle", "0"));
            mobStyleIndex = Integer.parseInt(properties.getProperty("mobStyle", "0"));
            tracerColourIndex = Integer.parseInt(properties.getProperty("tracerColour", "1"));
        } catch (IOException | NumberFormatException exception) {
            System.err.println("[Shadow Client] Could not load ESP settings: " + exception.getMessage());
        }
    }

    private static void save() {
        Properties properties = new Properties();
        properties.setProperty("playerColour", Integer.toString(playerColourIndex));
        properties.setProperty("mobColour", Integer.toString(mobColourIndex));
        properties.setProperty("playerStyle", Integer.toString(playerStyleIndex));
        properties.setProperty("mobStyle", Integer.toString(mobStyleIndex));
        properties.setProperty("tracerColour", Integer.toString(tracerColourIndex));
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream output = Files.newOutputStream(FILE)) {
                properties.store(output, "Shadow Client ESP settings");
            }
        } catch (IOException exception) {
            System.err.println("[Shadow Client] Could not save ESP settings: " + exception.getMessage());
        }
    }
}
