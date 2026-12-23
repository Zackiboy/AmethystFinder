package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/** Sends one /tpa request when a new player is selected by the crosshair. */
public final class ServerAutomationModules {
    private static boolean autoTpaEnabled;
    private static String lastTargetName = "";
    private static long nextTpaTick;

    private ServerAutomationModules() {}

    public static boolean isAutoTpaEnabled() {
        return autoTpaEnabled;
    }

    public static void toggleAutoTpa() {
        autoTpaEnabled = !autoTpaEnabled;
        lastTargetName = "";
        nextTpaTick = 0;
    }

    public static void tick(Minecraft client) {
        if (!autoTpaEnabled || client.player == null || client.level == null
                || client.screen != null || client.player.isSpectator()
                || !(client.crosshairPickEntity instanceof Player target)
                || target == client.player || !target.isAlive()) {
            if (!(client.crosshairPickEntity instanceof Player)) {
                lastTargetName = "";
            }
            return;
        }

        String targetName = target.getName().getString();
        if (targetName.isBlank() || targetName.equals(lastTargetName)) return;
        long now = client.level.getGameTime();
        if (now < nextTpaTick) return;

        if (client.getConnection() == null) return;
        client.getConnection().sendCommand("tpa " + targetName);
        lastTargetName = targetName;
        nextTpaTick = now + 200;
        client.player.displayClientMessage(
                net.minecraft.network.chat.Component.literal("Auto TPA: requested " + targetName), true);
    }
}
