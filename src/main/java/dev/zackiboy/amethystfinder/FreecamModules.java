package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Independent six-axis free camera. Player movement and rotation are not changed. */
public final class FreecamModules {
    private static boolean enabled;
    private static Vec3 offset = Vec3.ZERO;
    private static Vec3 velocity = Vec3.ZERO;
    private static double speed = 0.85;
    private static float cameraYaw;
    private static float cameraPitch;
    private static boolean noClip = true;
    private static final double[] SPEEDS = {0.25, 0.45, 0.65, 0.85, 1.1, 1.5, 2.0};

    private FreecamModules() {}

    public static boolean isEnabled() { return enabled; }
    public static Vec3 getOffset() { return enabled ? offset : Vec3.ZERO; }
    public static float getCameraYaw() { return cameraYaw; }
    public static float getCameraPitch() { return cameraPitch; }
    public static boolean isNoClip() { return noClip; }
    public static void toggleNoClip() { noClip = !noClip; }
    public static String getSpeedLabel() {
        return String.format(java.util.Locale.ROOT, "%.2fx", speed);
    }

    public static void cycleSpeed() {
        int current = 0;
        for (int i = 0; i < SPEEDS.length; i++) {
            if (Math.abs(SPEEDS[i] - speed) < 0.001) current = i;
        }
        speed = SPEEDS[(current + 1) % SPEEDS.length];
    }

    public static void toggle(Minecraft client) {
        if (enabled) {
            disable();
            return;
        }
        if (client.player != null && client.level != null) {
            FreeLookModules.disable();
            enabled = true;
            offset = Vec3.ZERO;
            velocity = Vec3.ZERO;
            cameraYaw = client.player.getYRot();
            cameraPitch = client.player.getXRot();
        }
    }

    /** Receives raw mouse movement while the detached camera is active. */
    public static void applyMouseDelta(double yawDelta, double pitchDelta) {
        if (!enabled) return;
        cameraYaw += (float) (yawDelta * 0.15);
        cameraPitch = (float) Math.max(-89.0, Math.min(89.0,
                cameraPitch + pitchDelta * 0.15));
    }

    public static void resetView(Minecraft client) {
        if (client.player == null) return;
        cameraYaw = client.player.getYRot();
        cameraPitch = client.player.getXRot();
    }

    public static void disable() {
        enabled = false;
        offset = Vec3.ZERO;
        velocity = Vec3.ZERO;
    }

    public static void tick(Minecraft client) {
        if (!enabled) return;
        if (client.player == null || client.level == null) {
            disable();
            return;
        }
        if (client.screen != null) {
            velocity = velocity.scale(0.5);
            return;
        }

        double yaw = Math.toRadians(cameraYaw);
        double pitch = Math.toRadians(cameraPitch);
        Vec3 forward = new Vec3(-Math.sin(yaw) * Math.cos(pitch),
                -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        Vec3 right = new Vec3(Math.cos(yaw), 0.0, Math.sin(yaw));
        Vec3 direction = Vec3.ZERO;

        if (client.options.keyUp.isDown()) direction = direction.add(forward);
        if (client.options.keyDown.isDown()) direction = direction.subtract(forward);
        if (client.options.keyRight.isDown()) direction = direction.add(right);
        if (client.options.keyLeft.isDown()) direction = direction.subtract(right);
        if (client.options.keyJump.isDown()) direction = direction.add(0.0, 1.0, 0.0);
        if (client.options.keyShift.isDown()) direction = direction.add(0.0, -1.0, 0.0);

        Vec3 desired = direction.lengthSqr() > 0.0
                ? direction.normalize().scale(speed) : Vec3.ZERO;
        velocity = velocity.scale(0.55).add(desired.scale(0.45));
        Vec3 nextOffset = offset.add(velocity);

        if (!noClip && velocity.lengthSqr() > 0.0001) {
            var start = client.player.getEyePosition().add(offset);
            var end = client.player.getEyePosition().add(nextOffset);
            var hit = client.level.clip(new net.minecraft.world.level.ClipContext(
                    start, end,
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, client.player));
            if (hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
                nextOffset = offset;
                velocity = Vec3.ZERO;
            }
        }
        offset = nextOffset;
    }
}
