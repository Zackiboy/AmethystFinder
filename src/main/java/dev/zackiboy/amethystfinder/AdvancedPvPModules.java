package dev.zackiboy.amethystfinder;

import java.util.Comparator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * PvP automation for explicitly permitted Minecraft servers.
 * Targets are always player entities already tracked by the local client.
 */
public final class AdvancedPvPModules {
    private static boolean killAuraEnabled;
    private static boolean aimAssistEnabled;
    private static boolean velocityEnabled;
    private static boolean reachEnabled;
    private static float attackRange = 3.2F;

    private AdvancedPvPModules() {}

    public static boolean isKillAuraEnabled() { return killAuraEnabled; }
    public static void toggleKillAura() { killAuraEnabled = !killAuraEnabled; }
    public static boolean isAimAssistEnabled() { return aimAssistEnabled; }
    public static void toggleAimAssist() { aimAssistEnabled = !aimAssistEnabled; }
    public static boolean isVelocityEnabled() { return velocityEnabled; }
    public static void toggleVelocity() { velocityEnabled = !velocityEnabled; }
    public static boolean isReachEnabled() { return reachEnabled; }
    public static void toggleReach() { reachEnabled = !reachEnabled; }

    public static float getAttackRange() { return attackRange; }

    public static void cycleAttackRange() {
        if (attackRange < 3.5F) attackRange = 4.0F;
        else if (attackRange < 4.5F) attackRange = 4.5F;
        else attackRange = 3.2F;
    }

    public static void tick(Minecraft client) {
        if (client.player == null || client.level == null || client.gameMode == null) return;
        var local = client.player;

        if (velocityEnabled && local.hurtTime > 0 && !local.isSpectator()
                && !local.getAbilities().invulnerable) {
            Vec3 velocity = local.getDeltaMovement();
            local.setDeltaMovement(0.0, velocity.y, 0.0);
        }

        if ((!killAuraEnabled && !aimAssistEnabled && !reachEnabled)
                || client.screen != null || local.isSpectator()
                || local.getAbilities().invulnerable || !local.isAlive()) {
            return;
        }

        Player target = findTarget(client, reachEnabled ? Math.max(attackRange, 4.5F) : 6.0F);
        if (target == null) return;

        if (aimAssistEnabled) {
            rotateToward(local, target, 0.32F);
        }

        if (!killAuraEnabled && !reachEnabled) return;
        if (local.getAttackStrengthScale(0.0F) < 0.999F) return;

        double allowedRange = reachEnabled ? Math.max(attackRange, 4.5F) : 3.2F;
        if (local.distanceTo(target) > allowedRange || !local.hasLineOfSight(target)) return;

        client.gameMode.attack(local, target);
        local.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
    }

    private static Player findTarget(Minecraft client, double range) {
        var local = client.player;
        Vec3 look = local.getViewVector(1.0F).normalize();
        double maxDistanceSquared = range * range;

        List<Player> targets = client.level.players().stream()
                .filter(candidate -> candidate != local)
                .filter(Player::isAlive)
                .filter(candidate -> !candidate.isSpectator())
                .filter(candidate -> local.distanceToSqr(candidate) <= maxDistanceSquared)
                .filter(local::hasLineOfSight)
                .filter(candidate -> {
                    Vec3 toward = candidate.getBoundingBox().getCenter()
                            .subtract(local.getEyePosition()).normalize();
                    return look.dot(toward) >= 0.35;
                })
                .sorted(Comparator.comparingDouble(local::distanceToSqr))
                .toList();

        return targets.isEmpty() ? null : targets.get(0);
    }

    private static void rotateToward(Player local, Player target, float strength) {
        Vec3 from = local.getEyePosition();
        Vec3 to = target.getBoundingBox().getCenter();
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double dz = to.z - from.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);

        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float targetPitch = (float) -Math.toDegrees(Math.atan2(dy, horizontal));
        float yawDelta = wrapDegrees(targetYaw - local.getYRot());
        float pitchDelta = wrapDegrees(targetPitch - local.getXRot());

        local.setYRot(local.getYRot() + yawDelta * strength);
        local.setXRot(local.getXRot() + pitchDelta * strength);
    }

    private static float wrapDegrees(float value) {
        value %= 360.0F;
        if (value >= 180.0F) value -= 360.0F;
        if (value < -180.0F) value += 360.0F;
        return value;
    }
}
