package dev.zackiboy.amethystfinder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;

/**
 * Optional PvP helpers for worlds/servers where client-side automation is allowed.
 * Triggerbot never aims or searches for targets: it only attacks a player already
 * selected by Minecraft's normal crosshair raycast.
 */
public final class CombatAssistModules {
    private static boolean autoSprintEnabled;
    private static boolean triggerbotEnabled;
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

    public static boolean isTriggerbotEnabled() {
        return triggerbotEnabled;
    }

    public static void setTriggerbotEnabled(boolean enabled) {
        triggerbotEnabled = enabled;
    }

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
                && !player.isCrouching()
                && !player.isPassenger()
                && !player.isFallFlying()
                && !player.isUsingItem()) {
            player.setSprinting(true);
        }

        if (!triggerbotEnabled || client.screen != null
                || player.isSpectator() || player.getAbilities().invulnerable
                || !player.isAlive()
                || !(client.crosshairPickEntity instanceof Player target)
                || target == player
                || !target.isAlive()
                || target.isSpectator()
                || !player.hasLineOfSight(target)
                || player.distanceToSqr(target) > 36.0
                || player.getAttackStrengthScale(0.0F) < 0.999F) {
            return;
        }

        client.gameMode.attack(player, target);
        player.swing(InteractionHand.MAIN_HAND);
    }

    /**
     * Returns only other player entities currently tracked by the client.
     * It does not discover hidden, unloaded, or server-untracked players.
     */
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

    /** Cardinal direction from the local player to a tracked player. */
    public static String directionTo(Player local, Player target) {
        double dx = target.getX() - local.getX();
        double dz = target.getZ() - local.getZ();
        if (Math.abs(dx) > Math.abs(dz)) {
            return dx >= 0.0 ? "E" : "W";
        }
        return dz >= 0.0 ? "S" : "N";
    }
}
