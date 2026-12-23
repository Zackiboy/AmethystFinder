package dev.zackiboy.amethystfinder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/** Movement utility and a radar for player entities already tracked by the client. */
public final class CombatAssistModules {
    private static boolean autoSprintEnabled;
    private static boolean sprintOnlyOnGround = true;
    private static boolean playerRadarEnabled;
    private static final int[] RADAR_RANGES = {32, 64, 96, 128};
    private static int radarRangeIndex = 1;

    private CombatAssistModules() {}

    public static boolean isAutoSprintEnabled() {
        return autoSprintEnabled;
    }

    public static void setAutoSprintEnabled(boolean enabled) {
        autoSprintEnabled = enabled;
    }

    public static boolean isSprintOnlyOnGround() { return sprintOnlyOnGround; }
    public static void toggleSprintOnlyOnGround() { sprintOnlyOnGround = !sprintOnlyOnGround; }

    public static boolean isPlayerRadarEnabled() {
        return playerRadarEnabled;
    }

    public static void setPlayerRadarEnabled(boolean enabled) {
        playerRadarEnabled = enabled;
    }

    public static int getRadarRange() {
        return RADAR_RANGES[radarRangeIndex];
    }

    public static void cycleRadarRange() {
        radarRangeIndex = (radarRangeIndex + 1) % RADAR_RANGES.length;
    }

    public static void tick(Minecraft client) {
        if (client.player == null || client.level == null || client.gameMode == null) {
            return;
        }

        Player player = client.player;
        if (autoSprintEnabled && client.screen == null
                && client.options.keyUp.isDown()
                && (!sprintOnlyOnGround || player.onGround())
                && !player.isCrouching()
                && !player.isPassenger()
                && !player.isFallFlying()
                && !player.isUsingItem()) {
            player.setSprinting(true);
        }
    }

    /** Only includes players whose entities are currently tracked by the client. */
    public static List<Player> getNearbyPlayers(Minecraft client) {
        if (client.player == null || client.level == null) {
            return List.of();
        }

        Player local = client.player;
        double maxDistanceSquared = (double) getRadarRange() * getRadarRange();
        List<Player> nearby = new ArrayList<>();

        for (Player other : client.level.players()) {
            if (other == local || !other.isAlive() || other.isSpectator()
                    || local.distanceToSqr(other) > maxDistanceSquared) {
                continue;
            }
            nearby.add(other);
        }

        nearby.sort(Comparator.comparingDouble(local::distanceToSqr));
        return List.copyOf(nearby);
    }

    public static String directionTo(Player local, Player target) {
        double dx = target.getX() - local.getX();
        double dz = target.getZ() - local.getZ();
        if (Math.abs(dx) > Math.abs(dz)) {
            return dx >= 0.0 ? "E" : "W";
        }
        return dz >= 0.0 ? "S" : "N";
    }
}
