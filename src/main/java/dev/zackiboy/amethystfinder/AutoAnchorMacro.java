package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;

/** Configurable respawn-anchor macro with server-confirmed steps and item checks. */
public final class AutoAnchorMacro {
    private enum Stage { SEARCH, WAIT_PLACE, CHARGE_ONE, WAIT_ONE, CHARGE_TWO, WAIT_TWO, DETONATE, COOLDOWN }

    private static boolean enabled;
    private static boolean autoSwitchItems = true;
    private static int actionDelayTicks = 2;
    private static Stage stage = Stage.SEARCH;
    private static BlockPos anchorPosition;
    private static LivingEntity target;
    private static long nextActionTick;
    private static int retries;
    private static boolean warnedDimension;
    private static boolean warnedItems;

    private AutoAnchorMacro() {}

    public static boolean isEnabled() { return enabled; }

    public static String getStatusLabel() {
        if (!enabled) return "Disabled";
        if (warnedDimension) return "Paused in Nether";
        if (warnedItems) return "Missing anchor or glowstone";
        return switch (stage) {
            case SEARCH -> "Searching for a target";
            case WAIT_PLACE -> "Waiting for anchor placement";
            case CHARGE_ONE, WAIT_ONE -> "Charging anchor";
            case CHARGE_TWO, WAIT_TWO -> "Adding second charge";
            case DETONATE -> "Waiting to detonate";
            case COOLDOWN -> "Cooldown";
        };
    }
    public static void setEnabled(boolean value) {
        enabled = value;
        clearCycle();
    }
    public static void toggleEnabled() { setEnabled(!enabled); }

    public static boolean isRunning() {
        return enabled && stage != Stage.SEARCH && stage != Stage.COOLDOWN;
    }

    public static int getActionDelayTicks() { return actionDelayTicks; }
    public static void cycleActionDelayTicks() {
        actionDelayTicks = actionDelayTicks >= 10 ? 1 : actionDelayTicks + 1;
    }

    public static boolean isAutoSwitchItems() { return autoSwitchItems; }
    public static void toggleAutoSwitchItems() { autoSwitchItems = !autoSwitchItems; }

    public static void tick(Minecraft client) {
        if (!enabled || client.player == null || client.level == null || client.gameMode == null
                || client.screen != null || client.player.isSpectator()) return;
        if (AutoCrystalModules.isBusy()) return;

        if (client.level.dimension() == Level.NETHER) {
            if (!warnedDimension) {
                notify(client, "Auto Anchor paused: anchors do not explode in this dimension.");
                warnedDimension = true;
            }
            clearCycle();
            return;
        }
        warnedDimension = false;

        long now = client.level.getGameTime();
        switch (stage) {
            case SEARCH -> acquire(client, now);
            case WAIT_PLACE -> verifyPlaced(client, now);
            case CHARGE_ONE -> charge(client, now, Stage.WAIT_ONE);
            case WAIT_ONE -> verifyCharge(client, now, Stage.CHARGE_TWO);
            case CHARGE_TWO -> charge(client, now, Stage.WAIT_TWO);
            case WAIT_TWO -> verifyCharge(client, now, Stage.DETONATE);
            case DETONATE -> detonate(client, now);
            case COOLDOWN -> { if (now >= nextActionTick) clearCycle(); }
        }
    }

    public static void clearWorldState() { clearCycle(); }

    private static void acquire(Minecraft client, long now) {
        target = AutoCrystalModules.findClosestTarget(client);
        if (target == null) return;

        anchorPosition = findAnchorPosition(client, target);
        if (anchorPosition == null) return;

        if (countHotbarItem(client, Items.RESPAWN_ANCHOR) < 1
                || countHotbarItem(client, Items.GLOWSTONE) < 2) {
            if (!warnedItems) {
                notify(client, "Auto Anchor paused: need an anchor and two glowstone.");
                warnedItems = true;
            }
            return;
        }
        warnedItems = false;

        int slot = findHotbarSlot(client, Items.RESPAWN_ANCHOR);
        if (slot < 0 || !selectAndUse(client, slot, topFace(anchorPosition.below()))) return;
        stage = Stage.WAIT_PLACE;
        nextActionTick = now + actionDelayTicks;
        retries = 0;
    }

    private static void verifyPlaced(Minecraft client, long now) {
        if (now < nextActionTick) return;
        if (anchorPosition == null || !targetValid(client)) {
            clearCycle();
            return;
        }
        if (client.level.getBlockState(anchorPosition).is(Blocks.RESPAWN_ANCHOR)) {
            stage = Stage.CHARGE_ONE;
            nextActionTick = now;
            return;
        }
        if (retries++ >= 3) {
            clearCycle();
            return;
        }
        int slot = findHotbarSlot(client, Items.RESPAWN_ANCHOR);
        if (slot < 0 || !selectAndUse(client, slot, topFace(anchorPosition.below()))) {
            clearCycle();
            return;
        }
        nextActionTick = now + actionDelayTicks;
    }

    private static void charge(Minecraft client, long now, Stage waitStage) {
        if (now < nextActionTick || anchorPosition == null || !targetValid(client)) return;
        if (!client.level.getBlockState(anchorPosition).is(Blocks.RESPAWN_ANCHOR)) {
            clearCycle();
            return;
        }
        int slot = findHotbarSlot(client, Items.GLOWSTONE);
        if (slot < 0 || !selectAndUse(client, slot, topFace(anchorPosition))) {
            if (!warnedItems) {
                notify(client, "Auto Anchor paused: glowstone is not in the hotbar.");
                warnedItems = true;
            }
            clearCycle();
            return;
        }
        stage = waitStage;
        nextActionTick = now + actionDelayTicks;
    }

    private static void verifyCharge(Minecraft client, long now, Stage nextStage) {
        if (now < nextActionTick || anchorPosition == null) return;
        if (!client.level.getBlockState(anchorPosition).is(Blocks.RESPAWN_ANCHOR)) {
            clearCycle();
            return;
        }
        if (client.level.getBlockState(anchorPosition).getValue(
                net.minecraft.world.level.block.RespawnAnchorBlock.CHARGE) < (nextStage == Stage.CHARGE_TWO ? 1 : 2)) {
            clearCycle();
            return;
        }
        stage = nextStage;
        nextActionTick = now;
    }

    private static void detonate(Minecraft client, long now) {
        if (now < nextActionTick || anchorPosition == null || !targetValid(client)) {
            if (anchorPosition == null || !targetValid(client)) clearCycle();
            return;
        }
        if (!client.level.getBlockState(anchorPosition).is(Blocks.RESPAWN_ANCHOR)
                || client.level.getBlockState(anchorPosition).getValue(
                        net.minecraft.world.level.block.RespawnAnchorBlock.CHARGE) < 2) {
            clearCycle();
            return;
        }

        int slot = findDetonationSlot(client);
        if (slot < 0 || !selectAndUse(client, slot, topFace(anchorPosition))) {
            clearCycle();
            return;
        }
        stage = Stage.COOLDOWN;
        nextActionTick = now + actionDelayTicks;
        anchorPosition = null;
        target = null;
    }

    private static boolean targetValid(Minecraft client) {
        return target != null && target.isAlive() && !target.isRemoved()
                && client.player.distanceToSqr(target) <= 36.0
                && Math.abs(target.getY() - client.player.getY()) <= 2.5;
    }

    private static BlockPos findAnchorPosition(Minecraft client, LivingEntity target) {
        Player player = client.player;
        double dx = target.getX() - player.getX();
        double dz = target.getZ() - player.getZ();
        Direction towardTarget = Math.abs(dx) >= Math.abs(dz)
                ? (dx >= 0 ? Direction.EAST : Direction.WEST)
                : (dz >= 0 ? Direction.SOUTH : Direction.NORTH);

        for (int distance = 1; distance <= 3; distance++) {
            BlockPos candidate = player.blockPosition().relative(towardTarget, distance);
            BlockPos support = candidate.below();
            if (!client.level.hasChunkAt(candidate)
                    || !client.level.getBlockState(candidate).canBeReplaced()
                    || !client.level.getBlockState(support).isFaceSturdy(
                            client.level, support, Direction.UP)) continue;
            AABB anchorBounds = new AABB(candidate);
            if (anchorBounds.intersects(player.getBoundingBox())
                    || anchorBounds.intersects(target.getBoundingBox())) continue;
            return candidate;
        }
        return null;
    }

    private static boolean selectAndUse(Minecraft client, int slot, BlockHitResult hit) {
        if (slot < 0 || slot > 8) return false;
        Player player = client.player;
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

    private static int findDetonationSlot(Minecraft client) {
        Player player = client.player;
        int selected = player.getInventory().getSelectedSlot();
        if (!player.getInventory().getItem(selected).is(Items.GLOWSTONE)
                && !player.getInventory().getItem(selected).is(Items.RESPAWN_ANCHOR)) return selected;
        if (!autoSwitchItems) return -1;
        for (int i = 0; i < 9; i++) {
            var stack = player.getInventory().getItem(i);
            if (!stack.is(Items.GLOWSTONE) && !stack.is(Items.RESPAWN_ANCHOR)) return i;
        }
        return -1;
    }

    private static int countHotbarItem(Minecraft client, Item item) {
        int total = 0;
        for (int i = 0; i < 9; i++) {
            var stack = client.player.getInventory().getItem(i);
            if (stack.is(item)) total += stack.getCount();
        }
        return total;
    }

    private static void faceBlock(Minecraft client, BlockPos blockPos) {
        Vec3 delta = Vec3.atCenterOf(blockPos).subtract(client.player.getEyePosition());
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        float yaw = (float) (Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(delta.y, horizontal));
        client.player.setYRot(yaw);
        client.player.setXRot(pitch);
        client.player.setYHeadRot(yaw);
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
        anchorPosition = null;
        target = null;
        nextActionTick = 0;
        retries = 0;
    }
}
