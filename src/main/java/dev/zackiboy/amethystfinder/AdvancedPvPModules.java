package dev.zackiboy.amethystfinder;

import java.util.Comparator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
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
    private static boolean autoCrystalEnabled;
    private static boolean autoHitCrystalEnabled;
    private static boolean anchorMacroEnabled;
    private static float attackRange = 3.2F;
    private static long nextCrystalTick;
    private static long nextAnchorTick;
    private static BlockPos pendingAnchor;

    private AdvancedPvPModules() {}

    public static boolean isKillAuraEnabled() { return killAuraEnabled; }
    public static void toggleKillAura() { killAuraEnabled = !killAuraEnabled; }
    public static boolean isAimAssistEnabled() { return aimAssistEnabled; }
    public static void toggleAimAssist() { aimAssistEnabled = !aimAssistEnabled; }
    public static boolean isVelocityEnabled() { return velocityEnabled; }
    public static void toggleVelocity() { velocityEnabled = !velocityEnabled; }
    public static boolean isReachEnabled() { return reachEnabled; }
    public static void toggleReach() { reachEnabled = !reachEnabled; }
    public static boolean isAutoCrystalEnabled() { return autoCrystalEnabled; }
    public static void toggleAutoCrystal() { autoCrystalEnabled = !autoCrystalEnabled; }
    public static boolean isAutoHitCrystalEnabled() { return autoHitCrystalEnabled; }
    public static void toggleAutoHitCrystal() { autoHitCrystalEnabled = !autoHitCrystalEnabled; }
    public static boolean isAnchorMacroEnabled() { return anchorMacroEnabled; }
    public static void toggleAnchorMacro() {
        anchorMacroEnabled = !anchorMacroEnabled;
        pendingAnchor = null;
        nextAnchorTick = 0;
    }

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

        if ((!killAuraEnabled && !aimAssistEnabled && !reachEnabled
                && !autoCrystalEnabled && !autoHitCrystalEnabled && !anchorMacroEnabled)
                || client.screen != null || local.isSpectator()
                || local.getAbilities().invulnerable || !local.isAlive()) {
            return;
        }

        Player target = findTarget(client, reachEnabled ? Math.max(attackRange, 4.5F) : 6.0F);
        if (target == null) {
            tickCrystal(client, null);
            tickAnchor(client, null);
            return;
        }

        tickCrystal(client, target);
        tickAnchor(client, target);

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

    private static void tickCrystal(Minecraft client, Player target) {
        if ((!autoCrystalEnabled && !autoHitCrystalEnabled) || target == null
                || client.level == null || client.player == null || client.gameMode == null
                || client.screen != null) return;

        long now = client.level.getGameTime();
        if (now < nextCrystalTick) return;

        var local = client.player;
        AABB search = target.getBoundingBox().inflate(5.0);
        List<EndCrystal> crystals = client.level.getEntitiesOfClass(
                EndCrystal.class, search,
                crystal -> crystal.isAlive() && crystal.distanceToSqr(target) <= 25.0);
        if (!crystals.isEmpty()) {
            EndCrystal crystal = crystals.stream()
                    .min(Comparator.comparingDouble(target::distanceToSqr)).orElse(null);
            if (crystal != null && local.getAttackStrengthScale(0.0F) >= 0.999F) {
                client.gameMode.attack(local, crystal);
                local.swing(InteractionHand.MAIN_HAND);
                nextCrystalTick = now + 2;
                return;
            }
        }

        BlockPos base = findCrystalBase(client, target);
        if (base != null) {
            int crystalSlot = findHotbarItem(local, Items.END_CRYSTAL);
            if (crystalSlot >= 0) {
                int oldSlot = local.getInventory().getSelectedSlot();
                local.getInventory().setSelectedSlot(crystalSlot);
                client.gameMode.useItemOn(local, InteractionHand.MAIN_HAND, topFace(base));
                local.swing(InteractionHand.MAIN_HAND);
                local.getInventory().setSelectedSlot(oldSlot);
                nextCrystalTick = now + 3;
                return;
            }
        }

        if (autoHitCrystalEnabled) {
            BlockPos place = findObsidianSpot(client, target);
            int obsidianSlot = findHotbarItem(local, Items.OBSIDIAN);
            if (place != null && obsidianSlot >= 0) {
                int oldSlot = local.getInventory().getSelectedSlot();
                local.getInventory().setSelectedSlot(obsidianSlot);
                client.gameMode.useItemOn(local, InteractionHand.MAIN_HAND, topFace(place.below()));
                local.swing(InteractionHand.MAIN_HAND);
                local.getInventory().setSelectedSlot(oldSlot);
                nextCrystalTick = now + 3;
            }
        }
    }

    private static BlockPos findCrystalBase(Minecraft client, Player target) {
        BlockPos origin = target.blockPosition();
        int[][] offsets = {{2,0},{-2,0},{0,2},{0,-2},{2,1},{-2,1},{1,2},{-1,2}};
        for (int[] offset : offsets) {
            BlockPos candidate = origin.offset(offset[0], -1, offset[1]);
            if (!client.level.hasChunkAt(candidate)) continue;
            var state = client.level.getBlockState(candidate);
            if (state.is(Blocks.OBSIDIAN) || state.is(Blocks.BEDROCK)) {
                if (client.level.getBlockState(candidate.above()).isAir()
                        && client.level.getBlockState(candidate.above(2)).isAir()) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private static BlockPos findObsidianSpot(Minecraft client, Player target) {
        BlockPos origin = target.blockPosition();
        int[][] offsets = {{2,0},{-2,0},{0,2},{0,-2},{2,1},{-2,1},{1,2},{-1,2}};
        for (int[] offset : offsets) {
            BlockPos candidate = origin.offset(offset[0], -1, offset[1]);
            BlockPos support = candidate.below();
            if (!client.level.hasChunkAt(candidate)
                    || !client.level.getBlockState(candidate).canBeReplaced()
                    || !client.level.getBlockState(candidate.above()).isAir()
                    || !client.level.getBlockState(candidate.above(2)).isAir()
                    || !client.level.getBlockState(support).isFaceSturdy(
                            client.level, support, Direction.UP)) {
                continue;
            }
            return candidate;
        }
        return null;
    }

    private static void tickAnchor(Minecraft client, Player target) {
        if (!anchorMacroEnabled || target == null || client.player == null
                || client.level == null || client.gameMode == null || client.screen != null
                || client.level.dimension() == Level.NETHER) {
            return;
        }

        long now = client.level.getGameTime();
        if (now < nextAnchorTick) return;

        var local = client.player;
        if (pendingAnchor == null || !client.level.getBlockState(pendingAnchor).is(Blocks.RESPAWN_ANCHOR)) {
            BlockPos place = findAnchorSpot(client, target);
            int anchorSlot = findHotbarItem(local, Items.RESPAWN_ANCHOR);
            if (place == null || anchorSlot < 0) return;
            int oldSlot = local.getInventory().getSelectedSlot();
            local.getInventory().setSelectedSlot(anchorSlot);
            client.gameMode.useItemOn(local, InteractionHand.MAIN_HAND, topFace(place.below()));
            local.swing(InteractionHand.MAIN_HAND);
            local.getInventory().setSelectedSlot(oldSlot);
            pendingAnchor = place.immutable();
            nextAnchorTick = now + 3;
            return;
        }

        if (!client.level.hasChunkAt(pendingAnchor)) return;
        var state = client.level.getBlockState(pendingAnchor);
        int charge = state.getValue(RespawnAnchorBlock.CHARGE);
        if (charge < 4) {
            int glowstoneSlot = findHotbarItem(local, Items.GLOWSTONE);
            if (glowstoneSlot < 0) return;
            int oldSlot = local.getInventory().getSelectedSlot();
            local.getInventory().setSelectedSlot(glowstoneSlot);
            client.gameMode.useItemOn(local, InteractionHand.MAIN_HAND, topFace(pendingAnchor));
            local.swing(InteractionHand.MAIN_HAND);
            local.getInventory().setSelectedSlot(oldSlot);
            nextAnchorTick = now + 2;
            return;
        }

        if (target.distanceToSqr(Vec3.atCenterOf(pendingAnchor)) > 20.25) {
            return;
        }

        // Right-clicking a charged anchor outside the Nether detonates it.
        client.gameMode.useItemOn(local, InteractionHand.MAIN_HAND, topFace(pendingAnchor));
        local.swing(InteractionHand.MAIN_HAND);
        pendingAnchor = null;
        nextAnchorTick = now + 25;
    }

    private static BlockPos findAnchorSpot(Minecraft client, Player target) {
        BlockPos origin = target.blockPosition();
        int[][] offsets = {{2,0},{-2,0},{0,2},{0,-2},{1,1},{-1,1},{1,-1},{-1,-1}};
        for (int[] offset : offsets) {
            BlockPos candidate = origin.offset(offset[0], -1, offset[1]);
            BlockPos support = candidate.below();
            if (!client.level.hasChunkAt(candidate)
                    || !client.level.getBlockState(candidate).canBeReplaced()
                    || !client.level.getBlockState(candidate.above()).isAir()
                    || !client.level.getBlockState(support).isFaceSturdy(
                            client.level, support, Direction.UP)) {
                continue;
            }
            return candidate;
        }
        return null;
    }

    private static int findHotbarItem(Player player, Item item) {
        for (int slot = 0; slot < 9; slot++) {
            if (player.getInventory().getItem(slot).is(item)) return slot;
        }
        return -1;
    }

    private static BlockHitResult topFace(BlockPos support) {
        return new BlockHitResult(Vec3.atCenterOf(support).add(0.0, 0.5, 0.0),
                Direction.UP, support, false);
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
