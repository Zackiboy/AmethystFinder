package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

/** Client-side reconnaissance toggles and a session waypoint snapper. */
public final class ReconModules {
    private static boolean playerEspEnabled;
    private static boolean tracersEnabled;
    private static boolean nameProtectEnabled;
    private static BlockPos waypoint;

    private ReconModules() {}

    public static boolean isPlayerEspEnabled() { return playerEspEnabled; }
    public static void togglePlayerEsp() { playerEspEnabled = !playerEspEnabled; }
    public static boolean isTracersEnabled() { return tracersEnabled; }
    public static void toggleTracers() { tracersEnabled = !tracersEnabled; }
    public static boolean isNameProtectEnabled() { return nameProtectEnabled; }
    public static void toggleNameProtect() { nameProtectEnabled = !nameProtectEnabled; }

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
        if (nameProtectEnabled && target == local) return "You";
        return target.getName().getString();
    }
}
