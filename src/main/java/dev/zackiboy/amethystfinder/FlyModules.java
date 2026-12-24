package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/** Toggleable player flight controls. The server remains authoritative in multiplayer. */
public final class FlyModules {
    private static final float[] SPEEDS = {0.05F, 0.075F, 0.10F, 0.14F, 0.18F, 0.24F};
    private static boolean enabled;
    private static int speedIndex = 2;
    private static Player trackedPlayer;
    private static boolean previousMayfly;
    private static boolean previousFlying;
    private static float previousFlyingSpeed = 0.05F;

    private FlyModules() {}

    public static boolean isEnabled() {
        return enabled;
    }

    public static String getSpeedLabel() {
        return String.format(java.util.Locale.ROOT, "%.3f", SPEEDS[speedIndex]);
    }

    public static void cycleSpeed() {
        speedIndex = (speedIndex + 1) % SPEEDS.length;
        if (enabled && trackedPlayer != null) {
            trackedPlayer.getAbilities().setFlyingSpeed(SPEEDS[speedIndex]);
        }
    }

    public static void toggle(Minecraft client) {
        if (enabled) {
            disable(client);
            return;
        }
        if (client == null || client.player == null || client.level == null) return;

        trackedPlayer = client.player;
        var abilities = trackedPlayer.getAbilities();
        previousMayfly = abilities.mayfly;
        previousFlying = abilities.flying;
        previousFlyingSpeed = abilities.getFlyingSpeed();
        enabled = true;
        applyFlight();
    }

    public static void tick(Minecraft client) {
        if (!enabled) return;
        if (client == null || client.player == null || client.level == null
                || client.player != trackedPlayer) {
            disable(client);
            return;
        }
        applyFlight();
    }

    private static void applyFlight() {
        if (!enabled || trackedPlayer == null) return;
        var abilities = trackedPlayer.getAbilities();
        abilities.mayfly = true;
        abilities.flying = true;
        abilities.setFlyingSpeed(SPEEDS[speedIndex]);
    }

    public static void disable(Minecraft client) {
        enabled = false;
        if (trackedPlayer != null) {
            var abilities = trackedPlayer.getAbilities();
            abilities.mayfly = previousMayfly;
            abilities.flying = previousFlying;
            abilities.setFlyingSpeed(previousFlyingSpeed);
        } else if (client != null && client.player != null) {
            client.player.getAbilities().flying = false;
        }
        trackedPlayer = null;
    }
}
