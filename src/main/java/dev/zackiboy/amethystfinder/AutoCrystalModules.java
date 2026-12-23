package dev.zackiboy.amethystfinder;

import java.util.Comparator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;

/**
 * Client-side crystal helper. It finds the nearest selected target within six
 * blocks and within a small vertical offset of the local player. The base is
 * placed on the player's Y-level in front of the player, toward the target,
 * leaving the crystal's spawn space clear of the target's hitbox.
 */
public final class AutoCrystalModules {
    public enum TargetMode {
        PLAYERS_ONLY("Players only"),
        PLAYERS_AND_MOBS("Players & mobs");

        private final String label;
        TargetMode(String label) { this.label = label; }
        public String label() { return label; }
    }

    private enum Stage {
        SEARCH, WAIT_FOR_OBSIDIAN, PLACE_CRYSTAL, WAIT_FOR_CRYSTAL, DETONATE, COOLDOWN
    }

    private static boolean enabled;
    private static boolean autoSwitchItems = true;
    private static int actionDelayTicks = 2;
    private static TargetMode targetMode = TargetMode.PLAYERS_ONLY;
    private static Stage stage = Stage.SEARCH;
    private static LivingEntity target;
    private static BlockPos basePosition;
    private static long nextActionTick;
    private static int retries;
    private static boolean warnedMissingObsidian;
    private static boolean warnedMissingCrystal;
    private static boolean warnedNoSpace;

    private AutoCrystalModules() {}

    public static boolean isEnabled() { return enabled; }

    public static String getStatusLabel() {
        if (!enabled) return "Disabled";
        if (warnedMissingObsidian) return "Missing obsidian in hotbar";
        if (warnedMissingCrystal) return "Missing end crystals in hotbar";
        if (warnedNoSpace) return "No clear crystal placement space";
        return switch (stage) {
            case SEARCH -> "Searching for a target";
            case WAIT_FOR_OBSIDIAN -> "Waiting for obsidian";
            case PLACE_CRYSTAL -> "Placing crystal";
            case WAIT_FOR_CRYSTAL -> "Waiting for crystal";
            case DETONATE -> "Waiting to detonate";
            case COOLDOWN -> "Cooldown";
        };
    }
    public static void setEnabled(boolean value) {
        enabled = value;
        clearCycle();
    }
    public static void toggleEnabled() { setEnabled(!enabled); }

    public static TargetMode getTargetMode() { return targetMode; }
    public static void cycleTargetMode() {
        targetMode = targetMode == TargetMode.PLAYERS_ONLY
                ? TargetMode.PLAYERS_AND_MOBS : TargetMode.PLAYERS_ONLY;
        clearCycle();
    }

    public static int getActionDelayTicks() { return actionDelayTicks; }
    public static void cycleActionDelayTicks() {
        actionDelayTicks = actionDelayTicks >= 10 ? 1 : actionDelayTicks + 1;
    }

    public static boolean isAutoSwitchItems() { return autoSwitchItems; }
    public static void toggleAutoSwitchItems() { autoSwitchItems = !autoSwitchItems; }

    public static boolean isBusy() {
        return enabled && stage != Stage.SEARCH;
    }

    public static void tick(Minecraft client) {
        if (!enabled) return;
        if (client.player == null || client.level == null || client.gameMode == null
                || client.screen != null || client.player.isSpectator()
                || client.player.getAbilities().invulnerable) {
            return;
        }
        if (AutoAnchorMacro.isRunning()) return;

        long now = client.level.getGameTime();
        switch (stage) {
            case SEARCH -> acquireTarget(client, now);
            case WAIT_FOR_OBSIDIAN -> verifyObsidian(client, now);
            case PLACE_CRYSTAL -> placeCrystal(client, now);
            case WAIT_FOR_CRYSTAL -> waitForCrystal(client, now);
            case DETONATE -> detonate(client, now);
            case COOLDOWN -> {
                if (now >= nextActionTick) clearCycle();
            }
        }
    }

    public static void clearWorldState() {
        clearCycle();
    }

    /** Shared target filter for the anchor macro so both modules follow one setting. */
    static LivingEntity findClosestTarget(Minecraft client) {
        if (client.player == null || client.level == null) return null;
        Player local = client.player;
        double maxDistanceSquared = 36.0;
        return client.level.getEntitiesOfClass(
                        LivingEntity.class,
                        local.getBoundingBox().inflate(6.0),
                        entity -> isValidTarget(local, entity, maxDistanceSquared))
                .stream()
                .min(Comparator.comparingDouble(local::distanceToSqr))
                .orElse(null);
    }

    private static boolean isValidTarget(Player local, LivingEntity entity,
                                         double maxDistanceSquared) {
        if (entity == local || !entity.isAlive() || entity.isRemoved()
                || entity instanceof Player player && player.isSpectator()
                || local.distanceToSqr(entity) > maxDistanceSquared
                || Math.abs(entity.getY() - local.getY()) > 2.5) {
            return false;
        }
        return targetMode == TargetMode.PLAYERS_ONLY
                ? entity instanceof Player
                : entity instanceof Player || entity instanceof Mob;
    }

    private static void acquireTarget(Minecraft client, long now) {
        target = findClosestTarget(client);
        if (target == null) return;

        int obsidianSlot = findHotbarSlot(client, Items.OBSIDIAN);
        int crystalSlot = findHotbarSlot(client, Items.END_CRYSTAL);
        if (obsidianSlot < 0) {
            if (!warnedMissingObsidian) {
                notify(client, "Auto Crystal paused: no obsidian in the hotbar.");
                warnedMissingObsidian = true;
            }
            target = null;
            return;
        }
        if (crystalSlot < 0) {
            if (!warnedMissingCrystal) {
                notify(client, "Auto Crystal paused: no end crystals in the hotbar.");
                warnedMissingCrystal = true;
            }
            target = null;
            return;
        }
        warnedMissingObsidian = false;
        warnedMissingCrystal = false;

        basePosition = findBasePosition(client, target);
        if (basePosition == null) {
            if (!warnedNoSpace) {
                notify(client, "Auto Crystal: no clear base position toward the target.");
                warnedNoSpace = true;
            }
            return;
        }
        warnedNoSpace = false;

        var baseState = client.level.getBlockState(basePosition);
        if (baseState.is(Blocks.OBSIDIAN) || baseState.is(Blocks.BEDROCK)) {
            stage = Stage.PLACE_CRYSTAL;
            nextActionTick = now;
            return;
        }

        int slot = findHotbarSlot(client, Items.OBSIDIAN);
        if (slot < 0) {
            if (!warnedMissingObsidian) {
                notify(client, "Auto Crystal paused: no obsidian in the hotbar.");
                warnedMissingObsidian = true;
            }
            target = null;
            basePosition = null;
            return;
        }
        if (!selectAndUse(client, slot, topFace(basePosition.below()))) return;

        stage = Stage.WAIT_FOR_OBSIDIAN;
        nextActionTick = now + actionDelayTicks;
        retries = 0;
    }

    private static void verifyObsidian(Minecraft client, long now) {
        if (now < nextActionTick) return;
        if (basePosition == null || !isTargetStillValid(client)) {
            clearCycle();
            return;
        }
        var state = client.level.getBlockState(basePosition);
        if (state.is(Blocks.OBSIDIAN) || state.is(Blocks.BEDROCK)) {
            stage = Stage.PLACE_CRYSTAL;
            nextActionTick = now;
            return;
        }
        if (retries++ >= 3) {
            clearCycle();
            return;
        }
        int slot = findHotbarSlot(client, Items.OBSIDIAN);
        if (slot < 0) {
            if (!warnedMissingObsidian) {
                notify(client, "Auto Crystal paused: no obsidian in the hotbar.");
                warnedMissingObsidian = true;
            }
            clearCycle();
            return;
        }
        selectAndUse(client, slot, topFace(basePosition.below()));
        nextActionTick = now + actionDelayTicks;
    }

    private static void placeCrystal(Minecraft client, long now) {
        if (now < nextActionTick) return;
        if (basePosition == null || !isTargetStillValid(client)) {
            clearCycle();
            return;
        }
        var state = client.level.getBlockState(basePosition);
        if (!state.is(Blocks.OBSIDIAN) && !state.is(Blocks.BEDROCK)) {
            stage = Stage.SEARCH;
            return;
        }

        int slot = findHotbarSlot(client, Items.END_CRYSTAL);
        if (slot < 0) {
            if (!warnedMissingCrystal) {
                notify(client, "Auto Crystal paused: no end crystals in the hotbar.");
                warnedMissingCrystal = true;
            }
            clearCycle();
            return;
        }
        if (!hasCrystalSpace(client, basePosition, target)) {
            stage = Stage.SEARCH;
            target = null;
            basePosition = null;
            return;
        }

        if (!selectAndUse(client, slot, topFace(basePosition))) return;
        stage = Stage.WAIT_FOR_CRYSTAL;
        nextActionTick = now + actionDelayTicks;
        retries = 0;
    }

    private static void waitForCrystal(Minecraft client, long now) {
        if (now < nextActionTick) return;
        if (basePosition == null) {
            clearCycle();
            return;
        }
        if (findCrystal(client, basePosition) != null) {
            stage = Stage.DETONATE;
            nextActionTick = now + actionDelayTicks;
            return;
        }
        if (retries++ >= 8) {
            clearCycle();
            return;
        }
        nextActionTick = now + 1;
    }

    private static void detonate(Minecraft client, long now) {
        if (now < nextActionTick) return;
        EndCrystal crystal = basePosition == null ? null : findCrystal(client, basePosition);
        if (crystal != null && client.player.distanceToSqr(crystal) <= 36.0) {
            facePosition(client, crystal.position());
            client.gameMode.attack(client.player, crystal);
            client.player.swing(InteractionHand.MAIN_HAND);
        }
        stage = Stage.COOLDOWN;
        nextActionTick = now + actionDelayTicks;
    }

    private static boolean isTargetStillValid(Minecraft client) {
        if (target == null || target.isRemoved() || !target.isAlive()
                || client.player.distanceToSqr(target) > 36.0) return false;
        return Math.abs(target.getY() - client.player.getY()) <= 2.5;
    }

    /**
     * Searches one to three blocks ahead on the player's Y-level. The crystal's
     * 1x2x1 spawn column must be empty and must not overlap the player/target.
     */
    private static BlockPos findBasePosition(Minecraft client, LivingEntity target) {
        Player player = client.player;
        Direction towardTarget = horizontalDirection(
                target.getX() - player.getX(), target.getZ() - player.getZ());
        for (int distance = 1; distance <= 3; distance++) {
            BlockPos candidate = player.blockPosition().relative(towardTarget, distance);
            if (!client.level.hasChunkAt(candidate)) continue;
            var state = client.level.getBlockState(candidate);
            boolean validBase = state.is(Blocks.OBSIDIAN) || state.is(Blocks.BEDROCK);
            boolean canPlaceObsidian = state.canBeReplaced()
                    && client.level.getBlockState(candidate.below()).isFaceSturdy(
                            client.level, candidate.below(), Direction.UP);
            if ((!validBase && !canPlaceObsidian)
                    || !hasCrystalSpace(client, candidate, target)) {
                continue;
            }
            return candidate;
        }
        return null;
    }

    private static boolean hasCrystalSpace(Minecraft client, BlockPos base, LivingEntity target) {
        if (!client.level.getBlockState(base.above()).isAir()
                || !client.level.getBlockState(base.above(2)).isAir()) return false;
        // End crystal placement checks the 1x2x1 column directly above the base.
        AABB crystalBounds = new AABB(
                base.getX(), base.getY() + 1.0, base.getZ(),
                base.getX() + 1.0, base.getY() + 3.0, base.getZ() + 1.0);
        return !crystalBounds.intersects(client.player.getBoundingBox())
                && (target == null || !crystalBounds.intersects(target.getBoundingBox()))
                && client.level.noCollision(null, crystalBounds);
    }

    private static EndCrystal findCrystal(Minecraft client, BlockPos base) {
        AABB bounds = new AABB(
                base.getX() - 0.6, base.getY() + 1.0, base.getZ() - 0.6,
                base.getX() + 1.6, base.getY() + 3.5, base.getZ() + 1.6);
        List<EndCrystal> crystals = client.level.getEntitiesOfClass(EndCrystal.class, bounds);
        return crystals.stream().min(Comparator.comparingDouble(
                entity -> entity.distanceToSqr(Vec3.atCenterOf(base.above())))).orElse(null);
    }

    private static Direction horizontalDirection(double dx, double dz) {
        return Math.abs(dx) >= Math.abs(dz)
                ? (dx >= 0.0 ? Direction.EAST : Direction.WEST)
                : (dz >= 0.0 ? Direction.SOUTH : Direction.NORTH);
    }

    private static void faceBlock(Minecraft client, BlockPos blockPos) {
        facePosition(client, Vec3.atCenterOf(blockPos));
    }

    private static void facePosition(Minecraft client, Vec3 position) {
        Vec3 delta = position.subtract(client.player.getEyePosition());
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        float yaw = (float) (Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(delta.y, horizontal));
        client.player.setYRot(yaw);
        client.player.setXRot(pitch);
        client.player.setYHeadRot(yaw);
    }

    private static boolean selectAndUse(Minecraft client, int slot, BlockHitResult hit) {
        Player player = client.player;
        if (slot < 0 || slot > 8) return false;
        int previous = player.getInventory().getSelectedSlot();
        if (!autoSwitchItems && previous != slot) return false;
        player.getInventory().setSelectedSlot(slot);
        if (client.getConnection() != null) {
            client.getConnection().send(new ServerboundSetCarriedItemPacket(slot));
        }
        faceBlock(client, hit.getBlockPos());
        client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit);
        player.swing(InteractionHand.MAIN_HAND);
        if (previous != slot) {
            player.getInventory().setSelectedSlot(previous);
            if (client.getConnection() != null) {
                client.getConnection().send(new ServerboundSetCarriedItemPacket(previous));
            }
        }
        return true;
    }

    private static int findHotbarSlot(Minecraft client, Item item) {
        for (int i = 0; i < 9; i++) {
            if (client.player.getInventory().getItem(i).is(item)) return i;
        }
        return -1;
    }

    private static BlockHitResult topFace(BlockPos support) {
        return new BlockHitResult(Vec3.atCenterOf(support).add(0.0, 0.5, 0.0),
                Direction.UP, support, false);
    }

    private static void notify(Minecraft client, String message) {
        if (client.player != null) {
            client.player.displayClientMessage(
                    net.minecraft.network.chat.Component.literal(message), true);
        }
    }

    private static void clearCycle() {
        stage = Stage.SEARCH;
        target = null;
        basePosition = null;
        nextActionTick = 0;
        retries = 0;
    }
}
