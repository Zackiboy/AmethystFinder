package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Refills the player's offhand after an undying totem is consumed.
 * The configurable delay is measured in client ticks (0-10).
 */
public final class AutoTotem {
    private static Level trackedLevel;
    private static Player trackedPlayer;
    private static boolean hadTotemInOffhand;
    private static boolean refillPending;
    private static int ticksRemaining;

    private AutoTotem() {
    }

    public static void tick(Minecraft client) {
        Player player = client.player;
        if (player == null || client.level == null) {
            reset();
            return;
        }

        if (trackedLevel != client.level || trackedPlayer != player) {
            reset();
            trackedLevel = client.level;
            trackedPlayer = player;
        }

        boolean hasTotem = player.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
        if (hasTotem) {
            hadTotemInOffhand = true;
            refillPending = false;
            ticksRemaining = 0;
            return;
        }

        if (hadTotemInOffhand) {
            hadTotemInOffhand = false;
            if (AmethystFinderConfig.isAutoTotemEnabled()) {
                refillPending = true;
                ticksRemaining = AmethystFinderConfig.getAutoTotemDelayTicks();
            }
        }

        if (!AmethystFinderConfig.isAutoTotemEnabled()) {
            refillPending = false;
            ticksRemaining = 0;
            return;
        }

        if (!refillPending) {
            return;
        }

        // Do not overwrite an item the player has deliberately placed in the offhand.
        if (!player.getOffhandItem().isEmpty()) {
            refillPending = false;
            ticksRemaining = 0;
            return;
        }

        if (ticksRemaining > 0) {
            ticksRemaining--;
            return;
        }

        // Only click the player's own inventory menu, never a chest or another container.
        if (client.screen != null || client.gameMode == null
                || player.containerMenu != player.inventoryMenu) {
            return;
        }

        int totemSlot = findTotemSlot(player);
        if (totemSlot < 0) {
            // Keep waiting: the totem may be moved back into the inventory later.
            return;
        }

        // Button 40 is the offhand swap target for ClickType.SWAP.
        client.gameMode.handleInventoryMouseClick(
                player.inventoryMenu.containerId, totemSlot, 40, ClickType.SWAP, player);
        refillPending = false;
        ticksRemaining = 0;
    }

    private static int findTotemSlot(Player player) {
        // Inventory indices 0-8 are hotbar slots (menu slots 36-44);
        // indices 9-35 map directly to the main inventory menu slots.
        for (int inventoryIndex = 0; inventoryIndex < player.getInventory().items.size(); inventoryIndex++) {
            if (player.getInventory().getItem(inventoryIndex).is(Items.TOTEM_OF_UNDYING)) {
                return inventoryIndex < 9 ? inventoryIndex + 36 : inventoryIndex;
            }
        }
        return -1;
    }

    private static void reset() {
        trackedLevel = null;
        trackedPlayer = null;
        hadTotemInOffhand = false;
        refillPending = false;
        ticksRemaining = 0;
    }
}
