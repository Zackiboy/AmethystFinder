package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

/** Client-side reconnaissance toggles and a session waypoint snapper. */
public final class ReconModules {
    private static boolean playerEspEnabled;
    private static boolean mobEspEnabled;
    private static boolean mobLabelsEnabled = true;
    private static boolean tracersEnabled;
    private static boolean nameProtectEnabled;
    private static final String[] SELF_LABELS = {"You", "Me", "Self"};
    private static int selfLabelIndex;
    private static final int[] ESP_COLOURS = {
            0xFFFF4D6D, 0xFF35D7FF, 0xFF65E572, 0xFFFFC857, 0xFFB58CFF, 0xFFFFFFFF
    };
    private static final String[] ESP_COLOUR_NAMES = {
            "Red", "Cyan", "Green", "Gold", "Purple", "White"
    };
    private static int espColourIndex;
    private static int tracerColourIndex = 1;
    private static BlockPos waypoint;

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

    public static int getEspColour() { return ESP_COLOURS[espColourIndex]; }
    public static String getEspColourName() { return ESP_COLOUR_NAMES[espColourIndex]; }
    public static void cycleEspColour() {
        espColourIndex = (espColourIndex + 1) % ESP_COLOURS.length;
    }
    public static int getTracerColour() { return ESP_COLOURS[tracerColourIndex]; }
    public static String getTracerColourName() { return ESP_COLOUR_NAMES[tracerColourIndex]; }
    public static void cycleTracerColour() {
        tracerColourIndex = (tracerColourIndex + 1) % ESP_COLOURS.length;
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
}
