package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Switches to an axe while the player under the crosshair is actively blocking
 * with a shield, then restores the previously selected hotbar slot.
 */
public final class AutoShieldBreaker {
    private static final Item[] AXES = {
            Items.NETHERITE_AXE, Items.DIAMOND_AXE, Items.IRON_AXE,
            Items.STONE_AXE, Items.GOLDEN_AXE, Items.WOODEN_AXE
    };

    private static boolean enabled;
    private static boolean switched;
    private static int previousSlot = -1;
    private static int forcedSlot = -1;

    private AutoShieldBreaker() {}

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    public static void toggleEnabled() {
        enabled = !enabled;
    }

    public static void tick(Minecraft client) {
        if (client.player == null || client.level == null || client.gameMode == null
                || client.screen != null || client.player.isSpectator() || !enabled) {
            restore(client);
            return;
        }

        if (!(client.crosshairPickEntity instanceof Player target)
                || target == client.player || !target.isAlive()
                || !target.isBlocking() || client.player.distanceToSqr(target) > 20.25) {
            restore(client);
            return;
        }

        int axeSlot = findBestAxe(client);
        if (axeSlot < 0) {
            restore(client);
            return;
        }

        int selected = client.player.getInventory().getSelectedSlot();
        if (switched) {
            if (selected != forcedSlot) {
                // Respect a manual hotbar change instead of fighting the player.
                switched = false;
                previousSlot = -1;
                forcedSlot = -1;
                return;
            }
            if (axeSlot != forcedSlot) {
                forcedSlot = axeSlot;
                selectSlot(client, axeSlot);
            }
            return;
        }

        if (selected == axeSlot) return;
        previousSlot = selected;
        forcedSlot = axeSlot;
        switched = true;
        selectSlot(client, axeSlot);
    }

    /** Restores a temporary axe selection when the Combat category is paused. */
    public static void onCombatPaused(Minecraft client) {
        restore(client);
    }

    public static void clearWorldState() {
        switched = false;
        previousSlot = -1;
        forcedSlot = -1;
    }

    private static int findBestAxe(Minecraft client) {
        for (Item axe : AXES) {
            for (int slot = 0; slot < 9; slot++) {
                if (client.player.getInventory().getItem(slot).is(axe)) return slot;
            }
        }
        return -1;
    }

    private static void restore(Minecraft client) {
        if (!switched) return;
        if (client != null && client.player != null
                && client.player.getInventory().getSelectedSlot() == forcedSlot
                && previousSlot >= 0 && previousSlot <= 8) {
            selectSlot(client, previousSlot);
        }
        switched = false;
        previousSlot = -1;
        forcedSlot = -1;
    }

    private static void selectSlot(Minecraft client, int slot) {
        client.player.getInventory().setSelectedSlot(slot);
        if (client.getConnection() != null) {
            client.getConnection().send(new ServerboundSetCarriedItemPacket(slot));
        }
    }
}
