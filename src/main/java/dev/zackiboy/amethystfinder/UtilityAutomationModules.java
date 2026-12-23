package dev.zackiboy.amethystfinder;

import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;

/** Client-side movement and mining automation. */
public final class UtilityAutomationModules {
    private static final Set<net.minecraft.world.item.Item> FOOD = Set.of(
            Items.BREAD, Items.COOKED_BEEF, Items.COOKED_PORKCHOP, Items.COOKED_CHICKEN,
            Items.COOKED_MUTTON, Items.COOKED_RABBIT, Items.COOKED_COD, Items.COOKED_SALMON,
            Items.BAKED_POTATO, Items.GOLDEN_CARROT, Items.CARROT, Items.APPLE,
            Items.GOLDEN_APPLE, Items.MELON_SLICE, Items.PUMPKIN_PIE, Items.COOKED_TROPICAL_FISH
    );

    private static boolean autoMineEnabled;
    private static boolean autoToolEnabled;
    private static boolean autoEatEnabled;
    private static boolean autoFireworkEnabled;
    private static int eatAtHunger = 14;
    private static long nextFireworkTick;
    private static BlockPos miningTarget;
    private static boolean miningStarted;
    private static int pearlReturnSlot = -1;

    private UtilityAutomationModules() {}

    public static boolean isAutoMineEnabled() { return autoMineEnabled; }
    public static void toggleAutoMine() { autoMineEnabled = !autoMineEnabled; resetMining(); }
    public static boolean isAutoToolEnabled() { return autoToolEnabled; }
    public static void toggleAutoTool() { autoToolEnabled = !autoToolEnabled; }
    public static boolean isAutoEatEnabled() { return autoEatEnabled; }
    public static void toggleAutoEat() { autoEatEnabled = !autoEatEnabled; }
    public static boolean isAutoFireworkEnabled() { return autoFireworkEnabled; }
    public static void toggleAutoFirework() { autoFireworkEnabled = !autoFireworkEnabled; }
    public static int getEatAtHunger() { return eatAtHunger; }

    public static void cycleEatAtHunger() {
        if (eatAtHunger == 10) eatAtHunger = 14;
        else if (eatAtHunger == 14) eatAtHunger = 17;
        else eatAtHunger = 10;
    }

    public static void tick(Minecraft client) {
        if (client.player == null || client.level == null || client.gameMode == null) {
            resetMining();
            return;
        }
        if (client.screen != null || client.player.isSpectator()) {
            resetMining();
            return;
        }

        if (autoToolEnabled) selectBestTool(client);
        if (autoMineEnabled) mineCrosshairBlock(client);
        else resetMining();
        if (autoEatEnabled) autoEat(client);
        if (autoFireworkEnabled) autoFirework(client);
    }

    private static void selectBestTool(Minecraft client) {
        if (!(client.hitResult instanceof BlockHitResult hit)) return;
        var state = client.level.getBlockState(hit.getBlockPos());
        if (state.isAir()) return;

        int selected = client.player.getInventory().getSelectedSlot();
        int bestSlot = selected;
        float bestSpeed = client.player.getInventory().getItem(selected).getDestroySpeed(state);

        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = client.player.getInventory().getItem(slot);
            float speed = stack.getDestroySpeed(state);
            if (stack.isCorrectToolForDrops(state)) speed += 1000.0F;
            if (speed > bestSpeed) {
                bestSpeed = speed;
                bestSlot = slot;
            }
        }
        if (bestSlot != selected) {
            client.player.getInventory().setSelectedSlot(bestSlot);
        }
    }

    private static void mineCrosshairBlock(Minecraft client) {
        if (!(client.hitResult instanceof BlockHitResult hit)) {
            resetMining();
            return;
        }

        BlockPos pos = hit.getBlockPos();
        if (!client.level.hasChunkAt(pos) || client.level.getBlockState(pos).isAir()) {
            resetMining();
            return;
        }

        if (!pos.equals(miningTarget)) {
            miningTarget = pos.immutable();
            miningStarted = false;
        }

        Direction direction = hit.getDirection();
        if (!miningStarted) {
            client.gameMode.startDestroyBlock(pos, direction);
            miningStarted = true;
        } else {
            client.gameMode.continueDestroyBlock(pos, direction);
        }
        client.player.swing(InteractionHand.MAIN_HAND);
    }

    private static void resetMining() {
        miningTarget = null;
        miningStarted = false;
    }

    private static void autoEat(Minecraft client) {
        Player player = client.player;
        if (player.getFoodData().getFoodLevel() > eatAtHunger || player.isUsingItem()) return;

        int selected = player.getInventory().getSelectedSlot();
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.isEmpty() || !FOOD.contains(stack.getItem())) continue;
            player.getInventory().setSelectedSlot(slot);
            client.gameMode.useItem(player, InteractionHand.MAIN_HAND);
            return;
        }
    }

    private static void autoFirework(Minecraft client) {
        Player player = client.player;
        if (!player.isFallFlying() || player.isUsingItem()) return;
        long now = client.level.getGameTime();
        if (now < nextFireworkTick) return;

        for (int slot = 0; slot < 9; slot++) {
            if (player.getInventory().getItem(slot).is(Items.FIREWORK_ROCKET)) {
                player.getInventory().setSelectedSlot(slot);
                client.gameMode.useItem(player, InteractionHand.MAIN_HAND);
                nextFireworkTick = now + 20;
                return;
            }
        }
    }

    public static void usePearl(Minecraft client) {
        if (client.player == null || client.level == null || client.gameMode == null
                || client.screen != null || client.player.isSpectator()) return;

        Player player = client.player;
        int pearlSlot = -1;
        for (int slot = 0; slot < 9; slot++) {
            if (player.getInventory().getItem(slot).is(Items.ENDER_PEARL)) {
                pearlSlot = slot;
                break;
            }
        }

        if (pearlSlot < 0) {
            for (int slot = 9; slot < 36; slot++) {
                if (player.getInventory().getItem(slot).is(Items.ENDER_PEARL)) {
                    client.gameMode.handleInventoryMouseClick(
                            player.inventoryMenu.containerId, slot,
                            player.getInventory().getSelectedSlot(),
                            net.minecraft.world.inventory.ClickType.SWAP, player);
                    pearlSlot = player.getInventory().getSelectedSlot();
                    break;
                }
            }
        }

        if (pearlSlot >= 0) {
            int previous = player.getInventory().getSelectedSlot();
            player.getInventory().setSelectedSlot(pearlSlot);
            client.gameMode.useItem(player, InteractionHand.MAIN_HAND);
            player.getInventory().setSelectedSlot(previous);
        } else {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "AmethystFinder: no Ender Pearl in your inventory."), true);
        }
    }
}
