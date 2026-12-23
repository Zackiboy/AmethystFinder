package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.phys.Vec3;

/** Flight movement for the boat the local player is currently riding. */
public final class BoatFlyModules {
    private static final double[] SPEEDS = {0.18, 0.25, 0.32, 0.42, 0.55, 0.72};
    private static boolean enabled;
    private static boolean noClip;
    private static int speedIndex = 2;
    private static Boat activeBoat;
    private static boolean previousNoPhysics;
    private static boolean previousNoGravity;

    private BoatFlyModules() {}

    public static boolean isEnabled() {
        return enabled;
    }

    public static boolean isNoClip() {
        return noClip;
    }

    public static void toggleNoClip() {
        noClip = !noClip;
        if (activeBoat != null) activeBoat.noPhysics = noClip || previousNoPhysics;
    }

    public static String getSpeedLabel() {
        return String.format(java.util.Locale.ROOT, "%.2f", SPEEDS[speedIndex]);
    }

    public static void cycleSpeed() {
        speedIndex = (speedIndex + 1) % SPEEDS.length;
    }

    public static void toggle(Minecraft client) {
        if (enabled) {
            disable();
        } else if (client != null && client.player != null && client.level != null) {
            enabled = true;
        }
    }

    public static void tick(Minecraft client) {
        if (!enabled) return;
        if (client == null || client.player == null || client.level == null) {
            disable();
            return;
        }

        Entity vehicle = client.player.getVehicle();
        if (!(vehicle instanceof Boat boat)) {
            restoreBoat();
            return;
        }

        if (activeBoat != boat) {
            restoreBoat();
            activeBoat = boat;
            previousNoPhysics = boat.noPhysics;
            previousNoGravity = boat.isNoGravity();
        }

        boat.setNoGravity(true);
        boat.noPhysics = noClip || previousNoPhysics;

        double forward = (client.options.keyUp.isDown() ? 1.0 : 0.0)
                - (client.options.keyDown.isDown() ? 1.0 : 0.0);
        double sideways = (client.options.keyRight.isDown() ? 1.0 : 0.0)
                - (client.options.keyLeft.isDown() ? 1.0 : 0.0);
        double yaw = Math.toRadians(client.player.getYRot());
        double moveX = -Math.sin(yaw) * forward + Math.cos(yaw) * sideways;
        double moveZ = Math.cos(yaw) * forward + Math.sin(yaw) * sideways;
        double length = Math.sqrt(moveX * moveX + moveZ * moveZ);
        if (length > 1.0) {
            moveX /= length;
            moveZ /= length;
        }

        double vertical = (client.options.keyJump.isDown() ? 1.0 : 0.0)
                - (client.options.keyShift.isDown() ? 1.0 : 0.0);
        double speed = SPEEDS[speedIndex];
        boat.setDeltaMovement(new Vec3(moveX * speed, vertical * speed, moveZ * speed));
    }

    public static void disable() {
        enabled = false;
        restoreBoat();
    }

    private static void restoreBoat() {
        if (activeBoat != null) {
            activeBoat.noPhysics = previousNoPhysics;
            activeBoat.setNoGravity(previousNoGravity);
            activeBoat = null;
        }
    }
}
