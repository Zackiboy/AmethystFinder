package dev.zackiboy.amethystfinder;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Small category panels for the in-game HUD. Panels can be positioned independently. */
public final class AmethystFinderHud {
    public record ModuleEntry(String name, boolean enabled) {}

    private static final List<String> CATEGORY_IDS =
            List.of("combat", "misc", "base_finding", "render", "client");
    private static final int PANEL_WIDTH = 142;
    private static final int HEADER_HEIGHT = 18;
    private static final int MODULE_START = 22;
    private static final int ROW_HEIGHT = 10;
    private static final int GAP = 8;
    private static final int DEFAULT_LEFT = 8;

    private AmethystFinderHud() {}

    public static List<String> categoryIds() {
        return CATEGORY_IDS;
    }

    public static int panelWidth() {
        return PANEL_WIDTH;
    }

    public static int headerHeight() {
        return HEADER_HEIGHT;
    }

    public static void render(GuiGraphics graphics, Minecraft client) {
        if (client == null || client.player == null || client.level == null
                || client.options.hideGui) {
            return;
        }
        renderPanels(graphics, client, client.getWindow().getGuiScaledWidth(),
                client.getWindow().getGuiScaledHeight(), false);
    }

    public static void renderPanels(GuiGraphics graphics, Minecraft client,
                                    int screenWidth, int screenHeight, boolean editing) {
        for (String id : CATEGORY_IDS) {
            int x = panelX(id, screenWidth, screenHeight, client);
            int y = panelY(id, screenWidth, screenHeight, client);
            drawPanel(graphics, client, id, x, y, editing);
        }
    }

    public static int panelX(String id, int screenWidth, int screenHeight, Minecraft client) {
        int index = CATEGORY_IDS.indexOf(id);
        if (index < 0) return DEFAULT_LEFT;
        int columns = columns(screenWidth);
        int defaultX = DEFAULT_LEFT + (index % columns) * (PANEL_WIDTH + GAP);
        int x = AmethystFinderUiConfig.getHudPanelX(id, defaultX);
        return Math.max(0, Math.min(Math.max(0, screenWidth - PANEL_WIDTH), x));
    }

    public static int panelY(String id, int screenWidth, int screenHeight, Minecraft client) {
        int index = CATEGORY_IDS.indexOf(id);
        if (index < 0) return DEFAULT_LEFT;
        int columns = columns(screenWidth);
        int row = index / columns;
        int defaultY = DEFAULT_LEFT;
        for (int priorRow = 0; priorRow < row; priorRow++) {
            int maxHeight = 0;
            int first = priorRow * columns;
            int last = Math.min(CATEGORY_IDS.size(), first + columns);
            for (int i = first; i < last; i++) {
                maxHeight = Math.max(maxHeight,
                        panelHeight(CATEGORY_IDS.get(i), client));
            }
            defaultY += maxHeight + GAP;
        }
        int y = AmethystFinderUiConfig.getHudPanelY(id, defaultY);
        int maxY = Math.max(0, screenHeight - Math.min(screenHeight,
                panelHeight(id, client)));
        return Math.max(0, Math.min(maxY, y));
    }

    public static int panelHeight(String id, Minecraft client) {
        int moduleCount = modules(id).size();
        int details = detailLines(id, client).size();
        return MODULE_START + moduleCount * ROW_HEIGHT
                + (details == 0 ? 5 : 10 + details * ROW_HEIGHT);
    }

    public static boolean isHeaderAt(String id, double mouseX, double mouseY,
                                     int screenWidth, int screenHeight, Minecraft client) {
        int x = panelX(id, screenWidth, screenHeight, client);
        int y = panelY(id, screenWidth, screenHeight, client);
        return mouseX >= x && mouseX <= x + PANEL_WIDTH
                && mouseY >= y && mouseY <= y + HEADER_HEIGHT;
    }

    private static int columns(int screenWidth) {
        boolean reserveMap = AmethystFinderUiConfig.isMinimapEnabled();
        int rightLimit = reserveMap ? screenWidth - 97 : screenWidth - 8;
        int count = 0;
        while (count < CATEGORY_IDS.size()
                && DEFAULT_LEFT + count * (PANEL_WIDTH + GAP) + PANEL_WIDTH <= rightLimit) {
            count++;
        }
        return Math.max(1, count);
    }

    private static void drawPanel(GuiGraphics graphics, Minecraft client, String id,
                                  int x, int y, boolean editing) {
        List<ModuleEntry> modules = modules(id);
        List<String> details = detailLines(id, client);
        int height = panelHeight(id, client);
        AmethystFinderUiConfig.Theme theme = AmethystFinderUiConfig.theme();

        graphics.fill(x + 2, y + 2, x + PANEL_WIDTH + 2, y + height + 2, 0x70000000);
        graphics.fill(x, y, x + PANEL_WIDTH, y + height, theme.panel());
        graphics.fill(x, y, x + PANEL_WIDTH, y + 2, theme.accent());
        graphics.fill(x, y + 2, x + 1, y + height - 1, theme.accentSecondary());
        graphics.fill(x, y + HEADER_HEIGHT, x + PANEL_WIDTH, y + HEADER_HEIGHT + 1,
                0x553F4B60);

        String title = switch (id) {
            case "base_finding" -> "BASE FINDING";
            default -> id.toUpperCase(Locale.ROOT);
        };
        graphics.drawString(client.font, title, x + 6, y + 5, theme.text(), true);
        if (editing) {
            graphics.drawString(client.font, "DRAG", x + PANEL_WIDTH - 32,
                    y + 5, theme.muted(), true);
        }

        for (int i = 0; i < modules.size(); i++) {
            ModuleEntry entry = modules.get(i);
            int rowY = y + MODULE_START + i * ROW_HEIGHT;
            int statusColour = entry.enabled() ? 0xFF66E5A0 : 0xFF8791A3;
            graphics.fill(x + 6, rowY + 3, x + 9, rowY + 6, statusColour);
            String status = entry.enabled() ? "ON" : "OFF";
            int statusX = x + PANEL_WIDTH - client.font.width(status) - 6;
            int nameMaxWidth = Math.max(28, statusX - (x + 14) - 5);
            graphics.drawString(client.font,
                    trimToWidth(client, entry.name(), nameMaxWidth),
                    x + 13, rowY, entry.enabled() ? theme.text() : theme.muted(), true);
            graphics.drawString(client.font, status, statusX, rowY,
                    statusColour, true);
        }

        if (!details.isEmpty()) {
            int separatorY = y + MODULE_START + modules.size() * ROW_HEIGHT + 3;
            graphics.fill(x + 6, separatorY, x + PANEL_WIDTH - 6,
                    separatorY + 1, 0x664C5870);
            int detailY = separatorY + 4;
            for (String detail : details) {
                graphics.drawString(client.font,
                        trimToWidth(client, detail, PANEL_WIDTH - 12),
                        x + 6, detailY, theme.muted(), true);
                detailY += ROW_HEIGHT;
            }
        }
    }

    private static String trimToWidth(Minecraft client, String text, int width) {
        if (client.font.width(text) <= width) return text;
        String shortened = text;
        while (!shortened.isEmpty() && client.font.width(shortened + "...") > width) {
            shortened = shortened.substring(0, shortened.length() - 1);
        }
        return shortened.isEmpty() ? "" : shortened + "...";
    }

    private static List<ModuleEntry> modules(String id) {
        return switch (id) {
            case "combat" -> List.of(
                    new ModuleEntry("Combat HUD", AmethystFinderPvpToolkitScreen.isHudEnabled()),
                    new ModuleEntry("Auto Totem", AutoTotem.isEnabled()),
                    new ModuleEntry("Spectator Alerts", AntiSpectatorMonitor.areAlertsEnabled()),
                    new ModuleEntry("Player Radar", CombatAssistModules.isPlayerRadarEnabled()),
                    new ModuleEntry("Auto Crystal", AutoCrystalModules.isEnabled()),
                    new ModuleEntry("Auto Anchor", AutoAnchorMacro.isEnabled()),
                    new ModuleEntry("Shield Breaker", AutoShieldBreaker.isEnabled()),
                    new ModuleEntry("Surround", CombatModules.isSurroundEnabled()),
                    new ModuleEntry("Block Refill", AutoRefill.isEnabled())
            );
            case "misc" -> List.of(
                    new ModuleEntry("Auto Sprint", CombatAssistModules.isAutoSprintEnabled()),
                    new ModuleEntry("Auto Firework", UtilityAutomationModules.isAutoFireworkEnabled()),
                    new ModuleEntry("Zoom", ClientExtrasModules.isZoomEnabled()),
                    new ModuleEntry("Auto Mine", UtilityAutomationModules.isAutoMineEnabled()),
                    new ModuleEntry("Auto Tool", UtilityAutomationModules.isAutoToolEnabled()),
                    new ModuleEntry("Auto Eat", UtilityAutomationModules.isAutoEatEnabled()),
                    new ModuleEntry("Auto TPA", ServerAutomationModules.isAutoTpaEnabled())
            );
            case "base_finding" -> List.of(
                    new ModuleEntry("Storage ESP", BaseFinderModules.isStorageEspEnabled()),
                    new ModuleEntry("Base Clues ESP", BaseFinderModules.isBaseCluesEnabled()),
                    new ModuleEntry("Advanced Clues", BaseFinderModules.isAdvancedCluesEnabled()),
                    new ModuleEntry("Storage HUD", BaseFinderModules.isHudEnabled()),
                    new ModuleEntry("Sus Chunk Finder", SusChunkFinderConfig.isEnabled()),
                    new ModuleEntry("Container Sounds", SoundFinderConfig.isModuleEnabled())
            );
            case "render" -> List.of(
                    new ModuleEntry("Player ESP", ReconModules.isPlayerEspEnabled()),
                    new ModuleEntry("Player Tracers", ReconModules.isTracersEnabled()),
                    new ModuleEntry("Mob ESP", ReconModules.isMobEspEnabled()),
                    new ModuleEntry("Amethyst Scanner", AmethystFinderConfig.isEnabled()),
                    new ModuleEntry("Surface Markers", AmethystFinderConfig.areMarkersVisible()),
                    new ModuleEntry("Block ESP", BlockEspConfig.isModuleEnabled()),
                    new ModuleEntry("Sound Finder", SoundFinderConfig.isModuleEnabled())
            );
            case "client" -> List.of(
                    new ModuleEntry("Shadow Scanning", AmethystFinderConfig.isEnabled()),
                    new ModuleEntry("Minimap", AmethystFinderUiConfig.isMinimapEnabled()),
                    new ModuleEntry("Name Protect", ReconModules.isNameProtectEnabled()),
                    new ModuleEntry("Freecam", FreecamModules.isEnabled()),
                    new ModuleEntry("Free Look", FreeLookModules.isEnabled()),
                    new ModuleEntry("Coordinates HUD", ClientExtrasModules.isCoordinatesHudEnabled()),
                    new ModuleEntry("Armour HUD", ClientExtrasModules.isArmourHudEnabled()),
                    new ModuleEntry("Totem Counter", ClientExtrasModules.isTotemCounterEnabled()),
                    new ModuleEntry("Threat Counter", ClientExtrasModules.isThreatCounterEnabled())
            );
            default -> List.of();
        };
    }

    private static List<String> detailLines(String id, Minecraft client) {
        if (client == null || client.player == null || client.level == null) {
            return List.of();
        }
        List<String> lines = new ArrayList<>();
        Player player = client.player;

        switch (id) {
            case "combat" -> {
                if (AmethystFinderPvpToolkitScreen.isHudEnabled()) {
                    int cooldown = Math.round(player.getAttackStrengthScale(0.0F) * 100.0F);
                    lines.add("HP " + Math.round(player.getHealth() * 10.0F) / 10.0F
                            + " | ARM " + player.getArmorValue() + " | ATK " + cooldown + "%");
                }
                if (AmethystFinderPvpToolkitScreen.isShowTargetDetails()
                        && client.crosshairPickEntity instanceof Player target && target != player) {
                    lines.add("Target " + target.getName().getString()
                            + " | " + Math.round(player.distanceTo(target)) + "b");
                }
                if (CombatAssistModules.isPlayerRadarEnabled()) {
                    List<Player> nearby = CombatAssistModules.getNearbyPlayers(client);
                    lines.add("Radar: " + Math.min(6, nearby.size()) + "/" + nearby.size()
                            + " players");
                    if (!nearby.isEmpty()) {
                        Player closest = nearby.get(0);
                        lines.add(closest.getName().getString() + "  "
                                + CombatAssistModules.directionTo(player, closest) + "  "
                                + Math.round(player.distanceTo(closest)) + "b");
                    }
                }
            }
            case "base_finding" -> {
                if (BaseFinderModules.isHudEnabled()) {
                    if (BaseFinderModules.isHudShowCounts()) {
                        lines.add("Storage " + BaseFinderModules.getStorageCount()
                                + " | clues " + BaseFinderModules.getBaseClueCount()
                                + " | advanced " + BaseFinderModules.getAdvancedBaseClueCount());
                    }
                    BlockPos nearest = BaseFinderModules.getNearestStorage();
                    if (BaseFinderModules.isHudShowNearest() && nearest != null) {
                        int distance = Math.round((float) Math.sqrt(
                                player.blockPosition().distSqr(nearest)));
                        lines.add("Near " + nearest.getX() + " " + nearest.getY() + " "
                                + nearest.getZ() + " (" + distance + "b)");
                    }
                }
            }
            case "client" -> {
                if (ClientExtrasModules.isCoordinatesHudEnabled()) {
                    BlockPos pos = player.blockPosition();
                    lines.add("XYZ " + pos.getX() + " " + pos.getY() + " " + pos.getZ()
                            + (ClientExtrasModules.isCoordinatesShowFacing()
                                    ? " " + player.getDirection().getName().toUpperCase(Locale.ROOT) : ""));
                }
                if (ClientExtrasModules.isArmourHudEnabled()) {
                    List<String> armour = new ArrayList<>();
                    for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                            EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
                        String value = durability(player.getItemBySlot(slot));
                        if (!value.isEmpty()) armour.add(value);
                    }
                    if (!armour.isEmpty()) lines.add("ARM " + String.join(" ", armour));
                }
                if (ClientExtrasModules.isTotemCounterEnabled()) {
                    lines.add("Totems: " + countTotems(player));
                }
                if (ClientExtrasModules.isThreatCounterEnabled()) {
                    lines.add("Hostile mobs: " + ClientExtrasModules.getNearbyThreats());
                }
            }
            default -> { }
        }
        return lines;
    }

    private static String durability(ItemStack stack) {
        if (stack.isEmpty()) return ClientExtrasModules.isShowEmptyArmourSlots() ? "—" : "";
        if (stack.getMaxDamage() <= 0) return "OK";
        int remaining = stack.getMaxDamage() - stack.getDamageValue();
        return Math.max(0, Math.round(remaining * 100.0F / stack.getMaxDamage())) + "%";
    }

    private static int countTotems(Player player) {
        int count = 0;
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(Items.TOTEM_OF_UNDYING)) count += stack.getCount();
        }
        if (ClientExtrasModules.isTotemCounterIncludeOffhand()) {
            ItemStack offhand = player.getOffhandItem();
            if (offhand.is(Items.TOTEM_OF_UNDYING)) count += offhand.getCount();
        }
        return count;
    }
}
