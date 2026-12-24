package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Items;

/**
 * Defensive totem helper. When enabled, it moves an inventory totem into
 * the offhand after the player's health falls below the selected threshold.
 */
public final class AutoTotem {
    private static final float[] THRESHOLDS = {4.0F, 6.0F, 8.0F, 10.0F};
    private static boolean enabled;
    private static int thresholdIndex = 1;
    private static long nextSwapTick;
    private static int swapDelayTicks = 10;
    private static boolean warnedMissingTotem;
    private static boolean hadOffhandTotem;

    private AutoTotem() {
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
        warnedMissingTotem = false;
    }

    public static float getThreshold() {
        return THRESHOLDS[thresholdIndex];
    }

    public static void cycleThreshold() {
        thresholdIndex = (thresholdIndex + 1) % THRESHOLDS.length;
    }

    /** Delay between offhand swaps, clamped to the supported 1–10 tick range. */
    public static int getSwapDelayTicks() {
        return swapDelayTicks;
    }

    public static void setSwapDelayTicks(int ticks) {
        swapDelayTicks = Math.max(1, Math.min(10, ticks));
    }

    public static void cycleSwapDelayTicks() {
        swapDelayTicks = swapDelayTicks >= 10 ? 1 : swapDelayTicks + 1;
    }

    public static void tick(Minecraft client) {
        if (!enabled || client.player == null || client.level == null
                || client.gameMode == null || client.screen != null) {
            return;
        }

        var player = client.player;
        if (player.isSpectator() || player.getAbilities().invulnerable) {
            return;
        }

        if (player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
            hadOffhandTotem = true;
            warnedMissingTotem = false;
            return;
        }

        boolean justPopped = hadOffhandTotem;
        hadOffhandTotem = false;
        float effectiveHealth = player.getHealth() + player.getAbsorptionAmount();
        if (!justPopped && effectiveHealth > getThreshold()) {
            return;
        }

        long gameTime = client.level.getGameTime();
        if (gameTime < nextSwapTick) {
            return;
        }

        var inventory = player.getInventory();
        for (int inventorySlot = 0; inventorySlot < 36; inventorySlot++) {
            if (!inventory.getItem(inventorySlot).is(Items.TOTEM_OF_UNDYING)) {
                continue;
            }

            int menuSlot = inventorySlot < 9
                    ? InventoryMenu.USE_ROW_SLOT_START + inventorySlot
                    : inventorySlot;
            client.gameMode.handleInventoryMouseClick(
                    player.inventoryMenu.containerId,
                    menuSlot,
                    40,
                    ClickType.SWAP,
                    player);
            nextSwapTick = gameTime + swapDelayTicks;
            warnedMissingTotem = false;
            player.displayClientMessage(
                    Component.literal("Auto Totem: moved a totem to your offhand."),
                    true);
            return;
        }

        if (!warnedMissingTotem) {
            warnedMissingTotem = true;
            player.displayClientMessage(
                    Component.literal("Auto Totem: no totem found in your inventory."),
                    true);
        }
    }
}
