package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;

/**
 * When enabled, watches the block the player is looking at. After the player
 * places a fresh respawn anchor, it charges it twice and performs the final
 * right-click, with server-state checks between each step.
 */
public final class AutoAnchorMacro {
    private enum Stage { SEARCH, CHARGE_ONE, WAIT_ONE, CHARGE_TWO, WAIT_TWO, DETONATE, COOLDOWN }

    private static boolean enabled;
    private static boolean autoSwitchItems = true;
    private static int actionDelayTicks = 2;
    private static Stage stage = Stage.SEARCH;
    private static BlockPos anchorPosition;
    private static long nextActionTick;
    private static boolean warnedDimension;
    private static boolean warnedItems;

    private AutoAnchorMacro() {}

    public static boolean isEnabled() { return enabled; }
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

        if (client.level.dimension() == Level.NETHER) {
            if (!warnedDimension) {
                notify(client, "Auto Anchor paused: respawn anchors are safe in the Nether.");
                warnedDimension = true;
            }
            clearCycle();
            return;
        }
        warnedDimension = false;

        long now = client.level.getGameTime();
        switch (stage) {
            case SEARCH -> acquirePlayerPlacedAnchor(client, now);
            case CHARGE_ONE -> charge(client, now, Stage.WAIT_ONE);
            case WAIT_ONE -> verifyCharge(client, now, Stage.CHARGE_TWO);
            case CHARGE_TWO -> charge(client, now, Stage.WAIT_TWO);
            case WAIT_TWO -> verifyCharge(client, now, Stage.DETONATE);
            case DETONATE -> detonate(client, now);
            case COOLDOWN -> { if (now >= nextActionTick) clearCycle(); }
        }
    }

    public static void clearWorldState() { clearCycle(); }

    /** Only starts on an uncharged anchor directly under the player's crosshair. */
    private static void acquirePlayerPlacedAnchor(Minecraft client, long now) {
        if (!(client.hitResult instanceof BlockHitResult hit)) return;
        BlockPos lookedAt = hit.getBlockPos();
        if (!client.level.hasChunkAt(lookedAt)
                || !client.level.getBlockState(lookedAt).is(Blocks.RESPAWN_ANCHOR)
                || client.player.distanceToSqr(Vec3.atCenterOf(lookedAt)) > 36.0) return;

        int charge = client.level.getBlockState(lookedAt).getValue(
                net.minecraft.world.level.block.RespawnAnchorBlock.CHARGE);
        if (charge != 0) return;

        if (countHotbarItem(client, Items.GLOWSTONE) < 2) {
            if (!warnedItems) {
                notify(client, "Auto Anchor paused: need two glowstone in your hotbar.");
                warnedItems = true;
            }
            return;
        }

        warnedItems = false;
        anchorPosition = lookedAt.immutable();
        stage = Stage.CHARGE_ONE;
        nextActionTick = now + actionDelayTicks;
    }

    private static void charge(Minecraft client, long now, Stage waitStage) {
        if (now < nextActionTick || anchorPosition == null) return;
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
        int requiredCharge = nextStage == Stage.CHARGE_TWO ? 1 : 2;
        if (client.level.getBlockState(anchorPosition).getValue(
                net.minecraft.world.level.block.RespawnAnchorBlock.CHARGE) < requiredCharge) {
            clearCycle();
            return;
        }
        stage = nextStage;
        nextActionTick = now;
    }

    private static void detonate(Minecraft client, long now) {
        if (now < nextActionTick || anchorPosition == null) return;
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

    private static BlockHitResult topFace(BlockPos blockPos) {
        return new BlockHitResult(Vec3.atCenterOf(blockPos).add(0.0, 0.5, 0.0),
                Direction.UP, blockPos, false);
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
        nextActionTick = 0;
    }
}
