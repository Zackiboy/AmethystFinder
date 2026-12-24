package dev.zackiboy.amethystfinder;

import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Small client-side quality-of-life and information modules.
 * All counters use entities and inventory data already available to this client.
 */
public final class ClientExtrasModules {
    private static boolean zoomEnabled;
    private static int previousFov = 70;
    private static final int[] ZOOM_FOVS = {15, 25, 30, 40, 50};
    private static int zoomFovIndex = 2;
    private static final int[] THREAT_RANGES = {16, 24, 32, 48, 64};
    private static int threatRangeIndex = 2;

    private static boolean coordinatesHudEnabled;
    private static boolean coordinatesShowFacing = true;
    private static boolean armourHudEnabled;
    private static boolean showEmptyArmourSlots = true;
    private static boolean totemCounterIncludeOffhand = true;
    private static boolean totemCounterEnabled;
    private static boolean threatCounterEnabled;
    private static boolean networkHudEnabled;

    private static int nearbyThreats;
    private static int ticksUntilThreatRefresh;

    private ClientExtrasModules() {}

    public static int getNearbyThreats() {
        return nearbyThreats;
    }

    public static int getZoomFov() { return ZOOM_FOVS[Math.floorMod(zoomFovIndex, ZOOM_FOVS.length)]; }
    public static void cycleZoomFov() {
        zoomFovIndex = (zoomFovIndex + 1) % ZOOM_FOVS.length;
        Minecraft client = Minecraft.getInstance();
        if (zoomEnabled && client.options != null) client.options.fov().set(getZoomFov());
    }
    public static int getThreatRange() { return THREAT_RANGES[Math.floorMod(threatRangeIndex, THREAT_RANGES.length)]; }
    public static void cycleThreatRange() { threatRangeIndex = (threatRangeIndex + 1) % THREAT_RANGES.length; }

    public static boolean isZoomEnabled() {
        return zoomEnabled;
    }

    public static void toggleZoom(Minecraft client) {
        if (client == null || client.options == null) return;

        if (!zoomEnabled) {
            previousFov = client.options.fov().get();
            zoomEnabled = true;
            client.options.fov().set(getZoomFov());
        } else {
            restoreZoom(client);
        }
    }

    public static void restoreZoom(Minecraft client) {
        if (client != null && client.options != null && zoomEnabled) {
            client.options.fov().set(previousFov);
        }
        zoomEnabled = false;
    }

    public static boolean isCoordinatesShowFacing() { return coordinatesShowFacing; }
    public static void toggleCoordinatesShowFacing() { coordinatesShowFacing = !coordinatesShowFacing; }

    public static boolean isCoordinatesHudEnabled() {
        return coordinatesHudEnabled;
    }

    public static void toggleCoordinatesHud() {
        coordinatesHudEnabled = !coordinatesHudEnabled;
    }

    public static boolean isShowEmptyArmourSlots() { return showEmptyArmourSlots; }
    public static void toggleShowEmptyArmourSlots() { showEmptyArmourSlots = !showEmptyArmourSlots; }
    public static boolean isTotemCounterIncludeOffhand() { return totemCounterIncludeOffhand; }
    public static void toggleTotemCounterIncludeOffhand() { totemCounterIncludeOffhand = !totemCounterIncludeOffhand; }

    public static boolean isArmourHudEnabled() {
        return armourHudEnabled;
    }

    public static void toggleArmourHud() {
        armourHudEnabled = !armourHudEnabled;
    }

    public static boolean isTotemCounterEnabled() {
        return totemCounterEnabled;
    }

    public static void toggleTotemCounter() {
        totemCounterEnabled = !totemCounterEnabled;
    }

    public static boolean isThreatCounterEnabled() {
        return threatCounterEnabled;
    }

    public static void toggleThreatCounter() {
        threatCounterEnabled = !threatCounterEnabled;
    }

    public static boolean isNetworkHudEnabled() { return networkHudEnabled; }
    public static void toggleNetworkHud() { networkHudEnabled = !networkHudEnabled; }

    public static void tick(Minecraft client) {
        if (client == null || client.player == null || client.level == null) {
            nearbyThreats = 0;
            ticksUntilThreatRefresh = 0;
            return;
        }

        if (zoomEnabled && client.options != null
                && client.options.fov().get() != getZoomFov()) {
            client.options.fov().set(getZoomFov());
        }

        if (!threatCounterEnabled) {
            nearbyThreats = 0;
            ticksUntilThreatRefresh = 0;
            return;
        }

        if (ticksUntilThreatRefresh-- <= 0) {
            Player player = client.player;
            List<Monster> monsters = client.level.getEntitiesOfClass(
                    Monster.class, player.getBoundingBox().inflate(getThreatRange()),
                    monster -> monster.isAlive() && !monster.isRemoved());
            nearbyThreats = monsters.size();
            ticksUntilThreatRefresh = 10;
        }
    }

    public static void renderHud(GuiGraphics graphics, Minecraft client) {
        if (client == null || client.player == null || client.level == null
                || client.options.hideGui) {
            return;
        }

        Player player = client.player;
        int screenWidth = client.getWindow().getGuiScaledWidth();
        int y = 8;
        int right = screenWidth - 8;

        if (coordinatesHudEnabled) {
            BlockPos pos = player.blockPosition();
            String direction = player.getDirection().getName().toUpperCase(Locale.ROOT);
            String line = "XYZ  " + pos.getX() + "  " + pos.getY() + "  " + pos.getZ()
                    + (coordinatesShowFacing ? "   " + direction : "");
            y = drawRight(graphics, client, line, right, y, 0xFF9BD5FF);
        }

        if (armourHudEnabled) {
            String armour = List.of(
                    durability(player.getItemBySlot(EquipmentSlot.HEAD)),
                    durability(player.getItemBySlot(EquipmentSlot.CHEST)),
                    durability(player.getItemBySlot(EquipmentSlot.LEGS)),
                    durability(player.getItemBySlot(EquipmentSlot.FEET)))
                    .stream().filter(value -> !value.isEmpty())
                    .collect(java.util.stream.Collectors.joining("  "));
            if (!armour.isEmpty()) {
                y = drawRight(graphics, client, "ARMOUR  " + armour,
                        right, y, 0xFFE7EAF2);
            }
        }

        if (totemCounterEnabled) {
            int count = 0;
            for (int slot = 0; slot < 36; slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (stack.is(Items.TOTEM_OF_UNDYING)) count += stack.getCount();
            }
            if (totemCounterIncludeOffhand) {
                ItemStack offhand = player.getOffhandItem();
                if (offhand.is(Items.TOTEM_OF_UNDYING)) count += offhand.getCount();
            }
            y = drawRight(graphics, client, "TOTEMS  " + count,
                    right, y, count > 0 ? 0xFF8DE0AE : 0xFFFF9B9B);
        }

        if (threatCounterEnabled) {
            y = drawRight(graphics, client, "HOSTILE MOBS  " + nearbyThreats + "  (" + getThreatRange() + " blocks)",
                    right, y, nearbyThreats > 0 ? 0xFFFFC078 : 0xFFB8C0CE);
        }

        if (networkHudEnabled) {
            var connection = client.getConnection();
            var playerInfo = connection == null ? null : connection.getPlayerInfo(player.getUUID());
            int latency = playerInfo == null ? -1 : playerInfo.getLatency();
            String ping = latency < 0 ? "—" : latency + " ms";
            y = drawRight(graphics, client,
                    "FPS  " + client.getFps() + "   PING  " + ping,
                    right, y, 0xFF9BD5FF);
        }
    }

    private static int drawRight(GuiGraphics graphics, Minecraft client,
                                 String text, int right, int y, int colour) {
        int x = Math.max(8, right - client.font.width(text));
        graphics.drawString(client.font, text, x, y, colour, true);
        return y + 12;
    }

    private static String durability(ItemStack stack) {
        if (stack.isEmpty()) return showEmptyArmourSlots ? "—" : "";
        if (stack.getMaxDamage() <= 0) return "OK";
        int remaining = stack.getMaxDamage() - stack.getDamageValue();
        int percent = Math.max(0, Math.round(remaining * 100.0F / stack.getMaxDamage()));
        return percent + "%";
    }
}
