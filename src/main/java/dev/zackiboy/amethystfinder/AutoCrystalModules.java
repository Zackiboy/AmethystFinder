package dev.zackiboy.amethystfinder;

import java.util.Comparator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;

/** Auto Crystal: sword-hit a nearby target into the air, then run a repeated crystal cycle. */
public final class AutoCrystalModules {
    public enum TargetMode {
        PLAYERS_ONLY("Players only"),
        PLAYERS_AND_MOBS("Players & mobs");

        private final String label;
        TargetMode(String label) { this.label = label; }
        public String label() { return label; }
    }

    private enum Stage {
        SEARCH,
        HIT_TARGET,
        WAIT_FOR_LAUNCH,
        FIND_BASE,
        WAIT_FOR_OBSIDIAN,
        PLACE_CRYSTAL,
        WAIT_FOR_CRYSTAL,
        DETONATE,
        CYCLE_DELAY
    }

    private static final double MAX_TARGET_DISTANCE_SQUARED = 36.0;
    private static final double LAUNCH_HEIGHT = 1.0;
    private static final int BASE_SEARCH_RADIUS = 4;

    private static boolean enabled;
    private static boolean autoSwitchItems = true;
    private static int actionDelayTicks = 2;
    private static TargetMode targetMode = TargetMode.PLAYERS_ONLY;
    private static Stage stage = Stage.SEARCH;
    private static LivingEntity target;
    private static BlockPos basePosition;
    private static double targetStartY;
    private static long nextActionTick;
    private static int retries;
    private static boolean warnedMissingSword;
    private static boolean warnedMissingObsidian;
    private static boolean warnedMissingCrystal;
    private static boolean warnedNoSpace;
    private static boolean forceHitTarget;

    private AutoCrystalModules() {}

    public static boolean isEnabled() { return enabled; }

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
            case HIT_TARGET -> hitTarget(client, now);
            case WAIT_FOR_LAUNCH -> waitForLaunch(client, now);
            case FIND_BASE -> findBase(client, now);
            case WAIT_FOR_OBSIDIAN -> verifyObsidian(client, now);
            case PLACE_CRYSTAL -> placeCrystal(client, now);
            case WAIT_FOR_CRYSTAL -> waitForCrystal(client, now);
            case DETONATE -> detonate(client, now);
            case CYCLE_DELAY -> {
                if (now >= nextActionTick) {
                    if (!isTargetInRange(client)) {
                        clearCycle();
                    } else if (target.onGround()) {
                        // The previous launch has ended. Re-arm the next hit from
                        // the target's current landing height instead of reusing
                        // the first launch's old Y coordinate.
                        targetStartY = target.getY();
                        basePosition = null;
                        retries = 0;
                        forceHitTarget = false;
                        stage = Stage.HIT_TARGET;
                        nextActionTick = now + Math.max(1, actionDelayTicks);
                    } else {
                        // Keep cycling while the target is still airborne.
                        stage = Stage.FIND_BASE;
                        nextActionTick = now;
                    }
                }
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
        return client.level.getEntitiesOfClass(
                        LivingEntity.class,
                        local.getBoundingBox().inflate(6.0),
                        entity -> isValidSharedTarget(local, entity))
                .stream()
                .min(Comparator.comparingDouble(local::distanceToSqr))
                .orElse(null);
    }

    private static boolean isValidSharedTarget(Player local, LivingEntity entity) {
        if (entity == local || !entity.isAlive() || entity.isRemoved()
                || entity instanceof Player player && player.isSpectator()
                || local.distanceToSqr(entity) > MAX_TARGET_DISTANCE_SQUARED
                || entity.blockPosition().getY() != local.blockPosition().getY() + 1) {
            return false;
        }
        return targetMode == TargetMode.PLAYERS_ONLY
                ? entity instanceof Player
                : entity instanceof Player || entity instanceof Mob;
    }

    private static LivingEntity findClosestCrystalTarget(Minecraft client) {
        Player local = client.player;
        return client.level.getEntitiesOfClass(
                        LivingEntity.class,
                        local.getBoundingBox().inflate(6.0),
                        entity -> entity != local && entity.isAlive() && !entity.isRemoved()
                                && !(entity instanceof Player player && player.isSpectator())
                                && local.distanceToSqr(entity) <= MAX_TARGET_DISTANCE_SQUARED
                                && (targetMode == TargetMode.PLAYERS_ONLY
                                    ? entity instanceof Player
                                    : entity instanceof Player || entity instanceof Mob))
                .stream()
                .min(Comparator.comparingDouble(local::distanceToSqr))
                .orElse(null);
    }

    private static void acquireTarget(Minecraft client, long now) {
        target = findClosestCrystalTarget(client);
        if (target == null) return;

        targetStartY = target.getY();
        basePosition = null;
        retries = 0;
        warnedMissingSword = false;
        warnedMissingObsidian = false;
        warnedMissingCrystal = false;
        warnedNoSpace = false;
        stage = Stage.HIT_TARGET;
        nextActionTick = now;
    }

    private static void hitTarget(Minecraft client, long now) {
        if (!isTargetInRange(client)) {
            clearCycle();
            return;
        }
        if (!forceHitTarget && hasReachedLaunchHeight()) {
            stage = Stage.FIND_BASE;
            nextActionTick = now;
            return;
        }
        if (now < nextActionTick) return;

        int swordSlot = findSwordSlot(client);
        if (swordSlot < 0) {
            if (!warnedMissingSword) {
                notify(client, autoSwitchItems
                        ? "Auto Crystal paused: put a sword in your hotbar."
                        : "Auto Crystal paused: hold a sword or enable auto-switch.");
                warnedMissingSword = true;
            }
            nextActionTick = now + 20;
            return;
        }
        warnedMissingSword = false;

        if (client.player.getAttackStrengthScale(0.5F) < 0.9F) {
            nextActionTick = now + 1;
            return;
        }

        Player player = client.player;
        int previousSlot = player.getInventory().getSelectedSlot();
        if (previousSlot != swordSlot) {
            player.getInventory().setSelectedSlot(swordSlot);
            sendSelectedSlot(client, swordSlot);
        }

        facePosition(client, target.getEyePosition());
        client.gameMode.attack(player, target);
        player.swing(InteractionHand.MAIN_HAND);

        if (previousSlot != swordSlot) {
            player.getInventory().setSelectedSlot(previousSlot);
            sendSelectedSlot(client, previousSlot);
        }

        forceHitTarget = false;
        stage = Stage.WAIT_FOR_LAUNCH;
        nextActionTick = now + Math.max(1, actionDelayTicks);
    }

    private static void waitForLaunch(Minecraft client, long now) {
        if (!isTargetInRange(client)) {
            clearCycle();
            return;
        }
        if (hasReachedLaunchHeight()) {
            stage = Stage.FIND_BASE;
            nextActionTick = now;
        } else if (now >= nextActionTick) {
            stage = Stage.HIT_TARGET;
        }
    }

    private static boolean hasReachedLaunchHeight() {
        return target != null && target.getY() > targetStartY + LAUNCH_HEIGHT;
    }

    private static void findBase(Minecraft client, long now) {
        if (!isTargetInRange(client)) {
            clearCycle();
            return;
        }
        if (now < nextActionTick) return;

        BlockPos existing = findNearestExistingBase(client, target);
        if (existing != null) {
            basePosition = existing;
            stage = Stage.PLACE_CRYSTAL;
            nextActionTick = now;
            return;
        }

        BlockPos placePosition = findNearestPlacePosition(client, target);
        if (placePosition == null) {
            if (!warnedNoSpace) {
                notify(client, "Auto Crystal: no valid crystal position below the target; trying another launch.");
                warnedNoSpace = true;
            }
            // The previous launch did not expose a valid placement spot. Reset
            // the baseline and force another hit to lift the target further.
            targetStartY = target.getY();
            forceHitTarget = true;
            stage = Stage.HIT_TARGET;
            nextActionTick = now + Math.max(1, actionDelayTicks);
            return;
        }
        warnedNoSpace = false;

        int obsidianSlot = findHotbarSlot(client, Items.OBSIDIAN);
        if (obsidianSlot < 0) {
            if (!warnedMissingObsidian) {
                notify(client, "Auto Crystal paused: no obsidian in the hotbar.");
                warnedMissingObsidian = true;
            }
            nextActionTick = now + 20;
            return;
        }
        warnedMissingObsidian = false;

        if (!selectAndUse(client, obsidianSlot, topFace(placePosition.below()))) {
            nextActionTick = now + 1;
            return;
        }
        basePosition = placePosition;
        stage = Stage.WAIT_FOR_OBSIDIAN;
        nextActionTick = now + Math.max(1, actionDelayTicks);
        retries = 0;
    }

    private static void verifyObsidian(Minecraft client, long now) {
        if (!isTargetInRange(client)) {
            clearCycle();
            return;
        }
        if (now < nextActionTick) return;

        if (basePosition != null && isCrystalBase(client, basePosition, target)) {
            stage = Stage.PLACE_CRYSTAL;
            nextActionTick = now;
            return;
        }
        if (retries++ >= 3) {
            basePosition = null;
            stage = Stage.FIND_BASE;
            nextActionTick = now + 1;
            return;
        }

        if (basePosition == null || !client.level.getBlockState(basePosition).canBeReplaced()) {
            basePosition = findNearestPlacePosition(client, target);
        }
        int slot = findHotbarSlot(client, Items.OBSIDIAN);
        if (basePosition == null || slot < 0
                || !selectAndUse(client, slot, topFace(basePosition.below()))) {
            stage = Stage.FIND_BASE;
            nextActionTick = now + Math.max(1, actionDelayTicks);
            return;
        }
        nextActionTick = now + Math.max(1, actionDelayTicks);
    }

    private static void placeCrystal(Minecraft client, long now) {
        if (!isTargetInRange(client)) {
            clearCycle();
            return;
        }
        if (now < nextActionTick) return;
        if (basePosition == null || !isCrystalBase(client, basePosition, target)) {
            basePosition = null;
            stage = Stage.FIND_BASE;
            nextActionTick = now + 1;
            return;
        }

        int crystalSlot = findHotbarSlot(client, Items.END_CRYSTAL);
        if (crystalSlot < 0) {
            if (!warnedMissingCrystal) {
                notify(client, "Auto Crystal paused: no end crystals in the hotbar.");
                warnedMissingCrystal = true;
            }
            nextActionTick = now + 20;
            return;
        }
        warnedMissingCrystal = false;

        if (!selectAndUse(client, crystalSlot, topFace(basePosition))) {
            nextActionTick = now + 1;
            return;
        }
        stage = Stage.WAIT_FOR_CRYSTAL;
        nextActionTick = now + Math.max(1, actionDelayTicks);
        retries = 0;
    }

    private static void waitForCrystal(Minecraft client, long now) {
        if (!isTargetInRange(client)) {
            clearCycle();
            return;
        }
        if (now < nextActionTick) return;

        EndCrystal crystal = basePosition == null ? null : findCrystal(client, basePosition);
        if (crystal != null) {
            stage = Stage.DETONATE;
            nextActionTick = now + Math.max(1, actionDelayTicks);
            return;
        }
        if (retries++ >= 8) {
            basePosition = null;
            stage = Stage.FIND_BASE;
            nextActionTick = now + 1;
            return;
        }
        nextActionTick = now + 1;
    }

    private static void detonate(Minecraft client, long now) {
        if (!isTargetInRange(client)) {
            clearCycle();
            return;
        }
        if (now < nextActionTick) return;

        EndCrystal crystal = basePosition == null ? null : findCrystal(client, basePosition);
        if (crystal != null && client.player.distanceToSqr(crystal) <= MAX_TARGET_DISTANCE_SQUARED) {
            facePosition(client, crystal.position());
            client.gameMode.attack(client.player, crystal);
            client.player.swing(InteractionHand.MAIN_HAND);
        }

        stage = Stage.CYCLE_DELAY;
        nextActionTick = now + Math.max(1, actionDelayTicks);
    }

    private static boolean isTargetInRange(Minecraft client) {
        return target != null && target.isAlive() && !target.isRemoved()
                && client.player.distanceToSqr(target) <= MAX_TARGET_DISTANCE_SQUARED;
    }

    private static BlockPos findNearestExistingBase(Minecraft client, LivingEntity target) {
        return nearbyBlocks(target)
                .filter(pos -> isBaseAtOrBelowTarget(pos, target))
                .filter(pos -> isCrystalBase(client, pos, target))
                .filter(pos -> {
                    var state = client.level.getBlockState(pos);
                    return state.is(Blocks.OBSIDIAN) || state.is(Blocks.BEDROCK);
                })
                .min(Comparator.comparingDouble(pos ->
                        Vec3.atCenterOf(pos).distanceToSqr(target.position())))
                .orElse(null);
    }

    private static BlockPos findNearestPlacePosition(Minecraft client, LivingEntity target) {
        return nearbyBlocks(target)
                .filter(pos -> isBaseAtOrBelowTarget(pos, target))
                .filter(pos -> client.level.getBlockState(pos).canBeReplaced())
                .filter(pos -> client.level.getBlockState(pos.below()).isFaceSturdy(
                        client.level, pos.below(), Direction.UP))
                .filter(pos -> hasCrystalSpace(client, pos, target))
                .min(Comparator.comparingDouble(pos ->
                        Vec3.atCenterOf(pos).distanceToSqr(target.position())))
                .orElse(null);
    }

    private static java.util.stream.Stream<BlockPos> nearbyBlocks(LivingEntity target) {
        BlockPos center = target.blockPosition();
        BlockPos min = new BlockPos(
                center.getX() - BASE_SEARCH_RADIUS,
                center.getY() - BASE_SEARCH_RADIUS,
                center.getZ() - BASE_SEARCH_RADIUS);
        BlockPos max = new BlockPos(
                center.getX() + BASE_SEARCH_RADIUS,
                center.getY() + 1,
                center.getZ() + BASE_SEARCH_RADIUS);
        return BlockPos.betweenClosedStream(min, max).map(BlockPos::immutable);
    }

    /** The obsidian base stays at or below the target; the crystal spawn point
     * (one block above the base) must be at least half a block below the target's feet.
     */
    private static boolean isBaseAtOrBelowTarget(BlockPos base, LivingEntity target) {
        return target != null
                && base.getY() <= target.blockPosition().getY()
                && base.getY() + 1.0 <= target.getY() - 0.5;
    }

    private static boolean isCrystalBase(Minecraft client, BlockPos base, LivingEntity target) {
        if (!isBaseAtOrBelowTarget(base, target)) return false;
        var state = client.level.getBlockState(base);
        if ((!state.is(Blocks.OBSIDIAN) && !state.is(Blocks.BEDROCK))
                || !client.level.getBlockState(base.above()).isAir()
                || !client.level.getBlockState(base.above(2)).isAir()) {
            return false;
        }
        return hasCrystalSpace(client, base, target);
    }

    private static boolean hasCrystalSpace(Minecraft client, BlockPos base, LivingEntity target) {
        if (!client.level.getBlockState(base.above()).isAir()
                || !client.level.getBlockState(base.above(2)).isAir()) {
            return false;
        }
        AABB crystalBounds = new AABB(
                base.getX() - 0.5, base.getY() + 1.0, base.getZ() - 0.5,
                base.getX() + 1.5, base.getY() + 3.0, base.getZ() + 1.5);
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

    private static int findSwordSlot(Minecraft client) {
        if (!autoSwitchItems) {
            int selected = client.player.getInventory().getSelectedSlot();
            return isSword(client.player.getInventory().getItem(selected).getItem())
                    ? selected : -1;
        }
        Item[] swords = {
                Items.NETHERITE_SWORD,
                Items.DIAMOND_SWORD,
                Items.IRON_SWORD,
                Items.STONE_SWORD,
                Items.GOLDEN_SWORD,
                Items.WOODEN_SWORD
        };
        for (Item sword : swords) {
            int slot = findHotbarSlot(client, sword);
            if (slot >= 0) return slot;
        }
        return -1;
    }

    private static boolean isSword(Item item) {
        return item == Items.NETHERITE_SWORD || item == Items.DIAMOND_SWORD
                || item == Items.IRON_SWORD || item == Items.STONE_SWORD
                || item == Items.GOLDEN_SWORD || item == Items.WOODEN_SWORD;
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
        if (previous != slot) {
            player.getInventory().setSelectedSlot(slot);
            sendSelectedSlot(client, slot);
        }
        facePosition(client, Vec3.atCenterOf(hit.getBlockPos()));
        var result = client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit);
        if (result.consumesAction()) {
            player.swing(InteractionHand.MAIN_HAND);
        }
        if (previous != slot) {
            player.getInventory().setSelectedSlot(previous);
            sendSelectedSlot(client, previous);
        }
        // Do not advance the state machine when Minecraft rejects this interaction.
        return result.consumesAction();
    }

    private static void sendSelectedSlot(Minecraft client, int slot) {
        if (client.getConnection() != null) {
            client.getConnection().send(new ServerboundSetCarriedItemPacket(slot));
        }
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
        targetStartY = 0.0;
        nextActionTick = 0;
        retries = 0;
        forceHitTarget = false;
    }
}
