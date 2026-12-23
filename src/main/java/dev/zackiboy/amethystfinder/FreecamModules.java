package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Detaches the render camera from the local player without moving the player entity. */
public final class FreecamModules {
    private static boolean enabled;
    private static Vec3 offset = Vec3.ZERO;
    private static double speed = 0.55;

    private FreecamModules() {}

    public static boolean isEnabled() { return enabled; }
    public static Vec3 getOffset() { return enabled ? offset : Vec3.ZERO; }

    public static void toggle(Minecraft client) {
        if (enabled) {
            disable();
            return;
        }
        if (client.player != null && client.level != null) {
            enabled = true;
            offset = Vec3.ZERO;
        }
    }

    public static void disable() {
        enabled = false;
        offset = Vec3.ZERO;
    }

    public static void tick(Minecraft client) {
        if (!enabled) return;
        if (client.player == null || client.level == null) {
            disable();
            return;
        }
        if (client.screen != null) return;

        float yaw = client.player.getYRot();
        double radians = Math.toRadians(yaw);
        Vec3 forward = new Vec3(-Math.sin(radians), 0.0, Math.cos(radians));
        Vec3 right = new Vec3(Math.cos(radians), 0.0, Math.sin(radians));
        Vec3 movement = Vec3.ZERO;

        if (client.options.keyUp.isDown()) movement = movement.add(forward);
        if (client.options.keyDown.isDown()) movement = movement.subtract(forward);
        if (client.options.keyRight.isDown()) movement = movement.add(right);
        if (client.options.keyLeft.isDown()) movement = movement.subtract(right);
        if (client.options.keyJump.isDown()) movement = movement.add(0.0, 1.0, 0.0);
        if (client.options.keyShift.isDown()) movement = movement.add(0.0, -1.0, 0.0);

        if (movement.lengthSqr() > 0.0) {
            offset = offset.add(movement.normalize().scale(speed));
        }
    }
}
