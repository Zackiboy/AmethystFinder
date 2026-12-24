package dev.zackiboy.amethystfinder;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;

/**
 * Target Hunter is an informational combat coach: it selects a nearby tracked
 * player and reports direction, distance and critical-hit timing. It never
 * changes movement, camera aim, attack input or sends interaction packets.
 */
public final class TargetHunterModules {
    private static final int[] RANGES = {8, 12, 16, 24, 32, 48, 64};
    private static boolean enabled;
    private static int rangeIndex = 3;
    private static UUID targetId;
    private static int refreshTicks;

    private TargetHunterModules() {}

    public static boolean isEnabled() { return enabled; }

    public static void toggle() {
        enabled = !enabled;
        targetId = null;
        refreshTicks = 0;
    }

    public static int getRange() { return RANGES[rangeIndex]; }

    public static void cycleRange() {
        rangeIndex = (rangeIndex + 1) % RANGES.length;
        targetId = null;
        refreshTicks = 0;
    }

    public static Player getTarget(Minecraft client) {
        if (!enabled || client == null || client.level == null || targetId == null) return null;
        for (Player candidate : client.level.players()) {
            if (candidate.getUUID().equals(targetId) && candidate.isAlive()
                    && !candidate.isSpectator() && client.player != null
                    && client.player.distanceToSqr(candidate) <= (double) getRange() * getRange()) return candidate;
        }
        return null;
    }

    public static void tick(Minecraft client) {
        if (!enabled || client == null || client.player == null || client.level == null) {
            targetId = null;
            return;
        }
        if (refreshTicks-- > 0 && getTarget(client) != null) return;
        refreshTicks = 5;
        Player local = client.player;
        double limit = (double) getRange() * getRange();
        List<? extends Player> candidates = client.level.players().stream()
                .filter(p -> p != local && p.isAlive() && !p.isSpectator())
                .filter(p -> local.distanceToSqr(p) <= limit)
                .sorted(Comparator.comparingDouble(local::distanceToSqr))
                .toList();
        targetId = candidates.isEmpty() ? null : candidates.get(0).getUUID();
    }

    public static String getTargetName(Minecraft client) {
        Player target = getTarget(client);
        return target == null ? "Searching..." : target.getName().getString();
    }

    public static String getTargetStatus(Minecraft client) {
        Player target = getTarget(client);
        if (target == null || client == null || client.player == null) return "No player in range";
        int distance = Math.round(client.player.distanceTo(target));
        return target.getName().getString() + "  "
                + CombatAssistModules.directionTo(client.player, target) + "  " + distance + " blocks";
    }

    public static String getCritCoachStatus(Minecraft client) {
        if (client == null || client.player == null) return "Unavailable";
        var player = client.player;
        if (player.isFallFlying() || player.isInWater() || player.isPassenger()
               ) return "Not ready";
        if (!player.onGround() && player.getDeltaMovement().y < -0.08) return "Falling — crit window";
        if (player.onGround()) return "Jump, then time the fall";
        return "Wait for downward movement";
    }

    public static void renderHud(GuiGraphics graphics, Minecraft client) {
        if (!enabled || client == null || client.player == null || client.level == null) return;
        int x = 8;
        int y = 8;
        String title = "TARGET HUNTER";
        String target = "Target: " + getTargetStatus(client);
        String coach = "Crit coach: " + getCritCoachStatus(client);
        int width = Math.max(client.font.width(title), Math.max(client.font.width(target), client.font.width(coach))) + 12;
        graphics.fill(x, y, x + width, y + 36, 0xB9101420);
        graphics.drawString(client.font, title, x + 6, y + 4, 0xFFB58CFF, false);
        graphics.drawString(client.font, target, x + 6, y + 15, 0xFFFFFFFF, false);
        graphics.drawString(client.font, coach, x + 6, y + 25, 0xFF8FE3C0, false);
    }

    public static void clearWorldState() {
        targetId = null;
        refreshTicks = 0;
    }
}
