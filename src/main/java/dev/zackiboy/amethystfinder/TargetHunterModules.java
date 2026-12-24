package dev.zackiboy.amethystfinder;

import java.util.Comparator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

/**
 * Passive Player Tracker. It reports the nearest eligible entity and a smoothed
 * direction indicator. It never changes player movement, camera aim, attack
 * input, or sends interaction packets.
 */
public final class TargetHunterModules {
    public enum TargetMode {
        PLAYERS_ONLY("Players only"),
        PLAYERS_AND_MOBS("Players & mobs");

        private final String label;
        TargetMode(String label) { this.label = label; }
        public String label() { return label; }
    }

    private static final int[] RANGES = {8, 12, 16, 24, 32, 48, 64};
    private static boolean enabled;
    private static int rangeIndex = 3;
    private static TargetMode targetMode = TargetMode.PLAYERS_ONLY;
    private static LivingEntity target;
    private static int refreshTicks;
    private static double smoothedDirection;
    private static boolean hasSmoothedDirection;

    private TargetHunterModules() {}

    public static boolean isEnabled() { return enabled; }

    public static void toggle() {
        enabled = !enabled;
        clearTarget();
    }

    public static int getRange() { return RANGES[rangeIndex]; }

    public static void cycleRange() {
        rangeIndex = (rangeIndex + 1) % RANGES.length;
        clearTarget();
    }

    public static TargetMode getTargetMode() { return targetMode; }

    public static void cycleTargetMode() {
        targetMode = targetMode == TargetMode.PLAYERS_ONLY
                ? TargetMode.PLAYERS_AND_MOBS : TargetMode.PLAYERS_ONLY;
        clearTarget();
    }

    public static LivingEntity getTarget(Minecraft client) {
        if (!enabled || client == null || client.player == null || target == null) return null;
        if (!isValidTarget(client.player, target)
                || client.player.distanceToSqr(target) > (double) getRange() * getRange()) {
            clearTarget();
            return null;
        }
        return target;
    }

    public static void tick(Minecraft client) {
        if (!enabled || client == null || client.player == null || client.level == null) {
            clearTarget();
            return;
        }

        Player local = client.player;
        double limit = (double) getRange() * getRange();
        if (refreshTicks-- <= 0 || !isCurrentTargetValid(local, limit)) {
            refreshTicks = 3;
            List<LivingEntity> candidates = client.level.getEntitiesOfClass(
                            LivingEntity.class,
                            local.getBoundingBox().inflate(getRange()),
                            entity -> entity != local && isValidTarget(local, entity)
                                    && local.distanceToSqr(entity) <= limit)
                    .stream()
                    .sorted(Comparator.comparingDouble(local::distanceToSqr))
                    .toList();
            target = candidates.isEmpty() ? null : candidates.get(0);
            if (target == null) hasSmoothedDirection = false;
        }

        if (target != null) {
            double desired = relativeDirection(local, target);
            if (!hasSmoothedDirection) {
                smoothedDirection = desired;
                hasSmoothedDirection = true;
            } else {
                smoothedDirection += wrapAngle(desired - smoothedDirection) * 0.28;
                smoothedDirection = wrapAngle(smoothedDirection);
            }
        }
    }

    private static boolean isCurrentTargetValid(Player local, double limit) {
        return target != null && isValidTarget(local, target)
                && local.distanceToSqr(target) <= limit;
    }

    private static boolean isValidTarget(Player local, LivingEntity entity) {
        if (entity == null || entity == local || !entity.isAlive() || entity.isRemoved()
                || entity instanceof Player player && player.isSpectator()) {
            return false;
        }
        return targetMode == TargetMode.PLAYERS_ONLY
                ? entity instanceof Player
                : entity instanceof Player || entity instanceof Mob;
    }

    private static double relativeDirection(Player local, LivingEntity other) {
        double dx = other.getX() - local.getX();
        double dz = other.getZ() - local.getZ();
        double yaw = Math.toRadians(local.getYRot());
        double right = dx * Math.cos(yaw) + dz * Math.sin(yaw);
        double forward = -dx * Math.sin(yaw) + dz * Math.cos(yaw);
        return Math.atan2(right, forward);
    }

    private static double wrapAngle(double angle) {
        while (angle > Math.PI) angle -= Math.PI * 2.0;
        while (angle < -Math.PI) angle += Math.PI * 2.0;
        return angle;
    }

    private static String directionArrow() {
        if (!hasSmoothedDirection) return "•";
        String[] arrows = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
        int sector = (int) Math.round(smoothedDirection / (Math.PI / 4.0));
        return arrows[(sector + 8) % 8];
    }

    public static String getTargetName(Minecraft client) {
        LivingEntity tracked = getTarget(client);
        return tracked == null ? "Searching..." : tracked.getName().getString();
    }

    public static String getTargetStatus(Minecraft client) {
        LivingEntity tracked = getTarget(client);
        if (tracked == null || client == null || client.player == null) {
            return "No target in range";
        }
        int distance = Math.round(client.player.distanceTo(tracked));
        return directionArrow() + " " + tracked.getName().getString()
                + "  " + distance + " blocks";
    }

    public static void renderHud(GuiGraphics graphics, Minecraft client) {
        if (!enabled || client == null || client.player == null || client.level == null) return;
        int x = 8;
        int y = 8;
        String title = "PLAYER TRACKER";
        String status = "Target: " + getTargetStatus(client);
        String settings = "Mode: " + targetMode.label() + "  Range: " + getRange() + "b";
        int width = Math.max(client.font.width(title),
                Math.max(client.font.width(status), client.font.width(settings))) + 12;
        graphics.fill(x, y, x + width, y + 46, 0xB9101420);
        graphics.drawString(client.font, title, x + 6, y + 4, 0xFF75D6E8, false);
        graphics.drawString(client.font, status, x + 6, y + 17, 0xFFFFFFFF, false);
        graphics.drawString(client.font, settings, x + 6, y + 31, 0xFF8FE3C0, false);
    }

    public static void clearWorldState() {
        clearTarget();
    }

    private static void clearTarget() {
        target = null;
        refreshTicks = 0;
        smoothedDirection = 0.0;
        hasSmoothedDirection = false;
    }
}
