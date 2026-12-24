package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Replenishes a low stack in the hotbar from a matching main-inventory stack. */
public final class AutoRefill {
    private static boolean enabled;
    private static long nextRefillTick;
    private static final int[] THRESHOLDS = {2, 4, 8, 16};
    private static int thresholdIndex = 1;

    private AutoRefill() {
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static int getThreshold() { return THRESHOLDS[Math.floorMod(thresholdIndex, THRESHOLDS.length)]; }
    public static void cycleThreshold() {
        thresholdIndex = (thresholdIndex + 1) % THRESHOLDS.length;
        nextRefillTick = 0;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
        nextRefillTick = 0;
    }

    private static boolean isSafeBuildingBlock(ItemStack stack) {
        return stack.is(Items.OBSIDIAN)
                || stack.is(Items.COBBLESTONE)
                || stack.is(Items.STONE)
                || stack.is(Items.DEEPSLATE)
                || stack.is(Items.COBBLED_DEEPSLATE)
                || stack.is(Items.DIRT)
                || stack.is(Items.NETHERRACK)
                || stack.is(Items.END_STONE)
                || stack.is(Items.GLASS)
                || stack.is(Items.OAK_PLANKS);
    }

    public static void tick(Minecraft client) {
        if (!enabled || client.player == null || client.level == null || client.gameMode == null
                || client.screen != null || client.player.isSpectator()) {
            return;
        }
        long now = client.level.getGameTime();
        if (now < nextRefillTick) {
            return;
        }

        var player = client.player;
        var inventory = player.getInventory();
        for (int hotbarSlot = 0; hotbarSlot < 9; hotbarSlot++) {
            ItemStack current = inventory.getItem(hotbarSlot);
            if (current.isEmpty() || current.getMaxStackSize() <= 1 || current.getCount() > getThreshold()
                    || !isSafeBuildingBlock(current)) {
                continue;
            }

            for (int inventorySlot = 9; inventorySlot < 36; inventorySlot++) {
                ItemStack candidate = inventory.getItem(inventorySlot);
                if (candidate.isEmpty()
                        || !ItemStack.isSameItemSameComponents(current, candidate)) {
                    continue;
                }

                client.gameMode.handleInventoryMouseClick(
                        player.inventoryMenu.containerId,
                        inventorySlot,
                        hotbarSlot,
                        ClickType.SWAP,
                        player);
                nextRefillTick = now + 12;
                return;
            }
        }
    }
}
