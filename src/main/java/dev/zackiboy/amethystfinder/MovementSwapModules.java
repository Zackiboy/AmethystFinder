package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Inventory-safe hotkey swap for Elytra and chestplate. */
public final class MovementSwapModules {
    private MovementSwapModules() {}

    public static boolean isElytraEquipped(Minecraft client) {
        return client != null && client.player != null
                && client.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
    }

    public static void toggleElytraChestplate(Minecraft client) {
        if (client.player == null || client.gameMode == null
                || (client.screen != null && !(client.screen instanceof AmethystFinderHudLayoutScreen))) return;
        Player player = client.player;

        ItemStack equipped = player.getItemBySlot(EquipmentSlot.CHEST);
        int wanted = equipped.is(Items.ELYTRA)
                ? findChestplate(player)
                : findInventoryItem(player, Items.ELYTRA);

        if (wanted < 0) {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "AmethystFinder: no Elytra or chestplate available to swap."), true);
            return;
        }

        swapInventoryItemIntoChest(client, wanted);
    }

    private static void swapInventoryItemIntoChest(Minecraft client, int inventorySlot) {
        Player player = client.player;
        int hotbarSlot = player.getInventory().getSelectedSlot();
        int menuSlot = toMenuSlot(inventorySlot);

        if (inventorySlot >= 9) {
            client.gameMode.handleInventoryMouseClick(
                    player.inventoryMenu.containerId, menuSlot, hotbarSlot, ClickType.SWAP, player);
        } else {
            hotbarSlot = inventorySlot;
        }

        client.gameMode.handleInventoryMouseClick(
                player.inventoryMenu.containerId, 6, hotbarSlot, ClickType.SWAP, player);
    }

    private static int findChestplate(Player player) {
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(Items.NETHERITE_CHESTPLATE)
                    || stack.is(Items.DIAMOND_CHESTPLATE)
                    || stack.is(Items.IRON_CHESTPLATE)
                    || stack.is(Items.CHAINMAIL_CHESTPLATE)
                    || stack.is(Items.GOLDEN_CHESTPLATE)
                    || stack.is(Items.LEATHER_CHESTPLATE)) {
                return i;
            }
        }
        return -1;
    }

    private static int findInventoryItem(Player player, net.minecraft.world.item.Item item) {
        for (int i = 0; i < 36; i++) {
            if (player.getInventory().getItem(i).is(item)) return i;
        }
        return -1;
    }

    private static int toMenuSlot(int inventorySlot) {
        return inventorySlot < 9
                ? InventoryMenu.USE_ROW_SLOT_START + inventorySlot
                : inventorySlot;
    }
}
