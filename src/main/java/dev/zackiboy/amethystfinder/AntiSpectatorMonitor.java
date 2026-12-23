package dev.zackiboy.amethystfinder;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * Alerts about spectator players already tracked by the local client.
 * It cannot reveal server-hidden or untracked entities.
 */
public final class AntiSpectatorMonitor {
    private static boolean alertsEnabled = true;
    private static int radius = 128;
    private static long lastAlertTick;
    private static final Set<UUID> alertedPlayers = new HashSet<>();

    private AntiSpectatorMonitor() {
    }

    public static boolean areAlertsEnabled() {
        return alertsEnabled;
    }

    public static void toggleAlerts() {
        alertsEnabled = !alertsEnabled;
    }

    public static int getRadius() {
        return radius;
    }

    public static void cycleRadius() {
        radius = radius == 64 ? 128 : radius == 128 ? 256 : 64;
        alertedPlayers.clear();
    }

    public static void clearWorldState() {
        alertedPlayers.clear();
        lastAlertTick = 0;
    }

    public static void tick(Minecraft client) {
        if (!alertsEnabled || client.player == null || client.level == null) {
            return;
        }
        long now = client.level.getGameTime();
        if (now - lastAlertTick < 20) {
            return;
        }

        for (Player other : client.level.players()) {
            if (other == client.player || !other.isSpectator()
                    || client.player.distanceToSqr(other) > (double) radius * radius) {
                continue;
            }
            if (alertedPlayers.add(other.getUUID())) {
                client.player.displayClientMessage(
                        Component.literal("[AmethystFinder] Spectator detected nearby: "
                                + other.getName().getString() + " (" + Math.round(client.player.distanceTo(other))
                                + " blocks)"),
                        false);
                lastAlertTick = now;
            }
        }
    }
}
