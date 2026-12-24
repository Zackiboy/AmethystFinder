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
    public record ModuleEntry(String id, String name, boolean enabled) {}

    private static final List<String> CATEGORY_IDS =
            List.of("combat", "misc", "donut", "render", "client", "world");
    private static final int PANEL_WIDTH = 98;
    private static final int HEADER_HEIGHT = 14;
    private static final int MODULE_START = 18;
    private static final int ROW_HEIGHT = 9;
    private static final int SETTING_HEIGHT = 9;
    private static final int SETTING_GAP = 2;
    private static final int GAP = 4;
    private static String expandedModuleId = "";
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
        int rightLimit = AmethystFinderUiConfig.isMinimapEnabled() ? screenWidth - 97 : screenWidth - 8;
        int groupWidth = columns * PANEL_WIDTH + (columns - 1) * GAP;
        int groupLeft = Math.max(DEFAULT_LEFT, (rightLimit - groupWidth) / 2);
        int defaultX = groupLeft + (index % columns) * (PANEL_WIDTH + GAP);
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
        int bodyHeight = 0;
        for (ModuleEntry module : modules(id)) {
            bodyHeight += ROW_HEIGHT;
            if (module.id().equals(expandedModuleId)) {
                bodyHeight += SETTING_GAP + settingsCount(module.id()) * SETTING_HEIGHT;
            }
        }
        int details = detailLines(id, client).size();
        return MODULE_START + bodyHeight + (details == 0 ? 5 : 10 + details * ROW_HEIGHT);
    }

    public static void toggleExpanded(String moduleId) {
        expandedModuleId = expandedModuleId.equals(moduleId) ? "" : moduleId;
    }

    public static String expandedModuleId() {
        return expandedModuleId;
    }

    private static int customSettingsCount(String id) {
        return switch (id) {
            case "freecam", "auto_crystal" -> 3;
            case "auto_totem" -> 2;
            case "free_look" -> 4;
            case "auto_anchor", "boat_fly" -> 2;
            case "macro", "local_identity", "auto_relog", "low_health_alerts",
                    "custom_sky", "custom_lighting",
                    "auto_sprint", "auto_firework", "zoom", "auto_mine", "auto_tool",
                    "auto_eat", "auto_tpa", "coordinates_hud", "armour_hud",
                    "totem_counter", "threat_counter" -> 1;
            case "target_hunter" -> 2;
            case "player_esp" -> 3;
            case "mob_esp" -> 4;
            case "block_esp" -> 2;
            case "sus_chunk" -> 14;
            case "storage_hud" -> 3;
            case "sound_finder", "container_sound_hunt" -> 3;
            case "player_radar", "spectator_alerts", "surround", "block_refill", "fly" -> 1;
            default -> 0;
        };
    }

    /** Every expanded module exposes a keybind row after its feature-specific settings. */
    private static int settingsCount(String id) {
        return customSettingsCount(id) + 1;
    }

    private static int moduleRowY(String category, int index) {
        int rowY = MODULE_START;
        List<ModuleEntry> entries = modules(category);
        for (int i = 0; i < index; i++) {
            rowY += ROW_HEIGHT;
            if (entries.get(i).id().equals(expandedModuleId)) {
                rowY += SETTING_GAP + settingsCount(entries.get(i).id()) * SETTING_HEIGHT;
            }
        }
        return rowY;
    }

    public record SettingHit(String moduleId, int settingIndex) {}

    public static ModuleHit expandArrowAt(double mouseX, double mouseY,
                                          int screenWidth, int screenHeight, Minecraft client) {
        for (String category : CATEGORY_IDS) {
            int x = panelX(category, screenWidth, screenHeight, client);
            int y = panelY(category, screenWidth, screenHeight, client);
            List<ModuleEntry> entries = modules(category);
            for (int i = 0; i < entries.size(); i++) {
                int rowY = y + moduleRowY(category, i);
                if (mouseX >= x + PANEL_WIDTH - 15 && mouseX <= x + PANEL_WIDTH - 2
                        && mouseY >= rowY - 1 && mouseY <= rowY + ROW_HEIGHT) {
                    return new ModuleHit(category, entries.get(i));
                }
            }
        }
        return null;
    }

    public static SettingHit settingAt(double mouseX, double mouseY,
                                       int screenWidth, int screenHeight, Minecraft client) {
        for (String category : CATEGORY_IDS) {
            int x = panelX(category, screenWidth, screenHeight, client);
            int y = panelY(category, screenWidth, screenHeight, client);
            for (ModuleEntry entry : modules(category)) {
                if (!entry.id().equals(expandedModuleId)) continue;
                int index = modules(category).indexOf(entry);
                int rowY = y + moduleRowY(category, index) + ROW_HEIGHT + SETTING_GAP;
                int count = settingsCount(entry.id());
                if (mouseX >= x + 4 && mouseX <= x + PANEL_WIDTH - 4
                        && mouseY >= rowY && mouseY < rowY + count * SETTING_HEIGHT) {
                    return new SettingHit(entry.id(),
                            Math.max(0, Math.min(count - 1, (int) ((mouseY - rowY) / SETTING_HEIGHT))));
                }
            }
        }
        return null;
    }

    public static String settingLabel(String id, int index) {
        if (index == customSettingsCount(id)) {
            String keyName = AmethystFinderKeybinds.moduleKeyName(id);
            return "Keybind: " + (keyName == null ? "Not available" : keyName);
        }
        return switch (id) {
            case "auto_sprint" -> "Sprint only on ground: " + onOff(CombatAssistModules.isSprintOnlyOnGround());
            case "auto_firework" -> "Rocket delay: " + UtilityAutomationModules.getFireworkCooldownTicks() + " ticks";
            case "zoom" -> "Zoom FOV: " + ClientExtrasModules.getZoomFov();
            case "auto_mine" -> "Mining interval: " + UtilityAutomationModules.getMineIntervalTicks() + " ticks";
            case "auto_tool" -> "Prefer correct tool: " + onOff(UtilityAutomationModules.isPreferCorrectTool());
            case "auto_eat" -> "Eat at hunger: " + UtilityAutomationModules.getEatAtHunger();
            case "auto_tpa" -> "TPA cooldown: " + ServerAutomationModules.getCooldownTicks() + " ticks";
            case "coordinates_hud" -> "Show facing: " + onOff(ClientExtrasModules.isCoordinatesShowFacing());
            case "armour_hud" -> "Show empty slots: " + onOff(ClientExtrasModules.isShowEmptyArmourSlots());
            case "totem_counter" -> "Include offhand: " + onOff(ClientExtrasModules.isTotemCounterIncludeOffhand());
            case "threat_counter" -> "Threat range: " + ClientExtrasModules.getThreatRange() + " blocks";
            case "storage_hud" -> switch (index) {
                case 0 -> "Show counts: " + onOff(BaseFinderModules.isHudShowCounts());
                case 1 -> "Show nearest: " + onOff(BaseFinderModules.isHudShowNearest());
                default -> "Refresh: " + BaseFinderModules.getHudRefreshTicks() + " ticks";
            };
            case "sound_finder", "container_sound_hunt" -> switch (index) {
                case 0 -> "Marker lifetime: " + SoundFinderConfig.getMarkerLifetimeSeconds() + " sec";
                case 1 -> "Render range: " + SoundFinderConfig.getMaxRenderDistance() + " blocks";
                default -> "Marker colour: #" + String.format(Locale.ROOT, "%06X",
                        SoundFinderConfig.getMarkerColor() & 0xFFFFFF);
            };
            case "auto_totem" -> switch (index) {
                case 0 -> "Health threshold: " + AutoTotem.getThreshold() + " HP";
                case 1 -> "Swap delay: " + AutoTotem.getSwapDelayTicks() + " ticks";
                default -> "Status: Auto Totem";
            };
            case "freecam" -> switch (index) {
                case 0 -> "Movement speed: " + FreecamModules.getSpeedLabel();
                case 1 -> "No Clip: " + onOff(FreecamModules.isNoClip());
                default -> "Reset camera angle";
            };
            case "boat_fly" -> index == 0
                    ? "Boat speed: " + BoatFlyModules.getSpeedLabel()
                    : "No Clip: " + onOff(BoatFlyModules.isNoClip());
            case "fly" -> "Flight speed: " + FlyModules.getSpeedLabel();
            case "free_look" -> switch (index) {
                case 0 -> "Camera distance: " + FreeLookModules.getDistance() + " blocks";
                case 1 -> "Through blocks: " + onOff(FreeLookModules.isThroughWalls());
                case 2 -> "Sensitivity: " + FreeLookModules.getSensitivityLabel();
                default -> "Invert vertical: " + onOff(FreeLookModules.isInvertVertical());
            };
            case "player_radar" -> "Radar range: " + CombatAssistModules.getRadarRange() + " blocks";
            case "spectator_alerts" -> "Detection radius: " + AntiSpectatorMonitor.getRadius() + " blocks";
            case "surround" -> "Placement delay: " + CombatModules.getActionDelayTicks() + " ticks";
            case "block_refill" -> "Refill threshold: " + AutoRefill.getThreshold();
            case "macro" -> "Edit key sequence";
            case "local_identity" -> "Edit local name and skin";
            case "auto_relog" -> "Configure reconnect target and delays";
            case "sus_chunk" -> switch (index) {
                case 0 -> "Minimum evidence: " + SusChunkFinderConfig.getMinimumCount();
                case 1 -> "Rescan interval: " + SusChunkFinderConfig.getRescanIntervalTicks() + " ticks";
                case 2 -> "Chests: " + onOff(SusChunkFinderConfig.isChestsEnabled());
                case 3 -> "Barrels: " + onOff(SusChunkFinderConfig.isBarrelsEnabled());
                case 4 -> "Hoppers: " + onOff(SusChunkFinderConfig.isHoppersEnabled());
                case 5 -> "Shulker boxes: " + onOff(SusChunkFinderConfig.isShulkersEnabled());
                case 6 -> "Ender chests: " + onOff(SusChunkFinderConfig.isEnderChestsEnabled());
                case 7 -> "Dispensers: " + onOff(SusChunkFinderConfig.isDispensersEnabled());
                case 8 -> "Droppers: " + onOff(SusChunkFinderConfig.isDroppersEnabled());
                case 9 -> "Workstations: " + onOff(SusChunkFinderConfig.isWorkstationsEnabled());
                case 10 -> "Redstone: " + onOff(SusChunkFinderConfig.isRedstoneEnabled());
                case 11 -> "Artificial lights: " + onOff(SusChunkFinderConfig.isArtificialLightsEnabled());
                case 12 -> "Tunnel shapes: " + onOff(SusChunkFinderConfig.isTunnelEvidenceEnabled());
                default -> "Marker colour: #" + String.format(Locale.ROOT, "%06X",
                        SusChunkFinderConfig.getMarkerColor() & 0xFFFFFF);
            };
            case "auto_crystal" -> switch (index) {
                case 0 -> "Targets: " + AutoCrystalModules.getTargetMode().label();
                case 1 -> "Action delay: " + AutoCrystalModules.getActionDelayTicks() + " ticks";
                default -> "Auto switch items: " + onOff(AutoCrystalModules.isAutoSwitchItems());
            };
            case "auto_anchor" -> index == 0
                    ? "Action delay: " + AutoAnchorMacro.getActionDelayTicks() + " ticks"
                    : "Auto switch items: " + onOff(AutoAnchorMacro.isAutoSwitchItems());
            case "player_esp" -> switch (index) {
                case 0 -> "Colour: " + ReconModules.getPlayerEspColourName();
                case 1 -> "Box style: " + ReconModules.getPlayerEspStyleName();
                default -> "Tracers: " + onOff(ReconModules.isTracersEnabled());
            };
            case "mob_esp" -> switch (index) {
                case 0 -> "Colour: " + ReconModules.getMobEspColourName();
                case 1 -> "Box style: " + ReconModules.getMobEspStyleName();
                case 2 -> "Labels: " + onOff(ReconModules.areMobLabelsEnabled());
                default -> "Choose mob types";
            };
            case "block_esp" -> index == 0
                    ? "Box style: " + BlockEspConfig.getRenderModeLabel()
                    : "Choose blocks and colours";
            case "low_health_alerts" -> "Alert below: " + CombatAssistModules.getLowHealthThreshold() + " HP";
            case "custom_sky" -> "Sky preset: " + WorldVisualModules.getSkyPresetName();
            case "custom_lighting" -> "Lighting: " + WorldVisualModules.getLightingPresetName();
            case "target_hunter" -> index == 0
                    ? "Range: " + TargetHunterModules.getRange() + " blocks"
                    : "Targets: " + TargetHunterModules.getTargetMode().label();
            default -> "No extra settings";
        };
    }

    public static void activateSetting(String id, int index, Minecraft client) {
        if (index == customSettingsCount(id)) {
            client.setScreen(new KeybindCaptureScreen(client.screen, id));
            return;
        }
        switch (id) {
            case "auto_sprint" -> CombatAssistModules.toggleSprintOnlyOnGround();
            case "auto_firework" -> UtilityAutomationModules.cycleFireworkCooldownTicks();
            case "zoom" -> ClientExtrasModules.cycleZoomFov();
            case "auto_mine" -> UtilityAutomationModules.cycleMineIntervalTicks();
            case "auto_tool" -> UtilityAutomationModules.togglePreferCorrectTool();
            case "auto_eat" -> UtilityAutomationModules.cycleEatAtHunger();
            case "auto_tpa" -> ServerAutomationModules.cycleCooldownTicks();
            case "coordinates_hud" -> ClientExtrasModules.toggleCoordinatesShowFacing();
            case "armour_hud" -> ClientExtrasModules.toggleShowEmptyArmourSlots();
            case "totem_counter" -> ClientExtrasModules.toggleTotemCounterIncludeOffhand();
            case "threat_counter" -> ClientExtrasModules.cycleThreatRange();
            case "storage_hud" -> {
                if (index == 0) BaseFinderModules.toggleHudShowCounts();
                else if (index == 1) BaseFinderModules.toggleHudShowNearest();
                else BaseFinderModules.cycleHudRefreshTicks();
            }
            case "sound_finder", "container_sound_hunt" -> {
                if (index == 0) SoundFinderConfig.cycleMarkerLifetime();
                else if (index == 1) SoundFinderConfig.cycleMaxRenderDistance();
                else SoundFinderConfig.cycleMarkerColour();
            }
            case "auto_totem" -> {
                if (index == 0) AutoTotem.cycleThreshold();
                else if (index == 1) AutoTotem.cycleSwapDelayTicks();
            }
            case "freecam" -> {
                if (index == 0) FreecamModules.cycleSpeed();
                else if (index == 1) FreecamModules.toggleNoClip();
                else FreecamModules.resetView(client);
            }
            case "boat_fly" -> {
                if (index == 0) BoatFlyModules.cycleSpeed();
                else BoatFlyModules.toggleNoClip();
            }
            case "fly" -> FlyModules.cycleSpeed();
            case "free_look" -> {
                if (index == 0) FreeLookModules.cycleDistance();
                else if (index == 1) FreeLookModules.toggleThroughWalls();
                else if (index == 2) FreeLookModules.cycleSensitivity();
                else FreeLookModules.toggleInvertVertical();
            }
            case "player_radar" -> CombatAssistModules.cycleRadarRange();
            case "spectator_alerts" -> AntiSpectatorMonitor.cycleRadius();
            case "surround" -> CombatModules.cycleActionDelayTicks();
            case "block_refill" -> AutoRefill.cycleThreshold();
            case "macro" -> client.setScreen(new MacroScreen());
            case "local_identity" -> client.setScreen(new LocalIdentityScreen(client.screen));
            case "auto_relog" -> client.setScreen(new AutoRelogScreen(client.screen));
            case "sus_chunk" -> {
                switch (index) {
                    case 0 -> SusChunkFinderConfig.cycleMinimumCount();
                    case 1 -> SusChunkFinderConfig.cycleRescanIntervalTicks();
                    case 2 -> SusChunkFinderConfig.toggleChests();
                    case 3 -> SusChunkFinderConfig.toggleBarrels();
                    case 4 -> SusChunkFinderConfig.toggleHoppers();
                    case 5 -> SusChunkFinderConfig.toggleShulkers();
                    case 6 -> SusChunkFinderConfig.toggleEnderChests();
                    case 7 -> SusChunkFinderConfig.toggleDispensers();
                    case 8 -> SusChunkFinderConfig.toggleDroppers();
                    case 9 -> SusChunkFinderConfig.toggleWorkstations();
                    case 10 -> SusChunkFinderConfig.toggleRedstone();
                    case 11 -> SusChunkFinderConfig.toggleArtificialLights();
                    case 12 -> SusChunkFinderConfig.toggleTunnelEvidence();
                    default -> SusChunkFinderConfig.cycleMarkerColour();
                }
            }
            case "auto_crystal" -> {
                if (index == 0) AutoCrystalModules.cycleTargetMode();
                else if (index == 1) AutoCrystalModules.cycleActionDelayTicks();
                else AutoCrystalModules.toggleAutoSwitchItems();
            }
            case "auto_anchor" -> {
                if (index == 0) AutoAnchorMacro.cycleActionDelayTicks();
                else AutoAnchorMacro.toggleAutoSwitchItems();
            }
            case "player_esp" -> {
                if (index == 0) ReconModules.cyclePlayerEspColour();
                else if (index == 1) ReconModules.cyclePlayerEspStyle();
                else ReconModules.toggleTracers();
            }
            case "mob_esp" -> {
                if (index == 0) ReconModules.cycleMobEspColour();
                else if (index == 1) ReconModules.cycleMobEspStyle();
                else if (index == 2) ReconModules.toggleMobLabels();
                else client.setScreen(new MobEspScreen());
            }
            case "block_esp" -> {
                if (index == 0) BlockEspConfig.cycleRenderMode();
                else client.setScreen(new BlockEspScreen());
            }
            case "low_health_alerts" -> CombatAssistModules.cycleLowHealthThreshold();
            case "custom_sky" -> WorldVisualModules.cycleSkyPreset();
            case "custom_lighting" -> WorldVisualModules.cycleLightingPreset();
            case "target_hunter" -> {
                if (index == 0) TargetHunterModules.cycleRange();
                else TargetHunterModules.cycleTargetMode();
            }
            default -> { }
        }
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
        List<ModuleEntry> entries = modules(id);
        List<String> details = detailLines(id, client);
        int height = panelHeight(id, client);
        AmethystFinderUiConfig.Theme theme = AmethystFinderUiConfig.theme();
        int accent = categoryAccent(id);

        fillRoundedRect(graphics, x + 2, y + 2, x + PANEL_WIDTH + 2,
                y + height + 2, 0x65000000, 4);
        fillRoundedRect(graphics, x, y, x + PANEL_WIDTH, y + height,
                0xD10B0F17, 4);
        fillRoundedRect(graphics, x + 3, y + 1, x + PANEL_WIDTH - 3, y + 3,
                accent, 1);
        graphics.drawString(client.font, categoryTitle(id),
                x + 6, y + 5, theme.text(), true);
        if (editing) {
            fillRoundedRect(graphics, x + PANEL_WIDTH - 8, y + 5,
                    x + PANEL_WIDTH - 5, y + 8, accent, 2);
        }

        int rowY = y + MODULE_START;
        for (ModuleEntry entry : entries) {
            boolean expanded = entry.id().equals(expandedModuleId);
            int statusColour = entry.enabled() ? 0xFF63E6A1 : 0xFF657080;
            if (expanded) {
                fillRoundedRect(graphics, x + 3, rowY - 1, x + PANEL_WIDTH - 3,
                        rowY + ROW_HEIGHT, 0x303F83D8, 2);
            }

            String label = entry.name().toUpperCase(Locale.ROOT);
            int maxLabelWidth = PANEL_WIDTH - 24;
            graphics.drawString(client.font, trimToWidth(client, label, maxLabelWidth),
                    x + 6, rowY, entry.enabled() ? theme.text() : 0xFF9CA6B5, true);
            fillRoundedRect(graphics, x + PANEL_WIDTH - 13, rowY + 1,
                    x + PANEL_WIDTH - 8, rowY + 6, statusColour, 3);

            if (expanded) {
                int settingsY = rowY + ROW_HEIGHT + SETTING_GAP;
                int settingsHeight = settingsCount(entry.id()) * SETTING_HEIGHT;
                fillRoundedRect(graphics, x + 3, settingsY - 1,
                        x + PANEL_WIDTH - 3, settingsY + settingsHeight, 0xB51A2230, 3);
                for (int setting = 0; setting < settingsCount(entry.id()); setting++) {
                    String settingText = settingLabel(entry.id(), setting);
                    boolean interactive = settingIsInteractive(entry.id(), setting);
                    int settingY = settingsY + setting * SETTING_HEIGHT;
                    if (interactive) {
                        fillRoundedRect(graphics, x + 5, settingY - 1,
                                x + PANEL_WIDTH - 5, settingY + SETTING_HEIGHT - 1,
                                0x243E83D8, 2);
                    }
                    graphics.drawString(client.font,
                            trimToWidth(client, settingText, PANEL_WIDTH - 12),
                            x + 6, settingY,
                            interactive ? theme.accentSecondary() : theme.muted(), true);
                }
                rowY = settingsY + settingsHeight;
            } else {
                rowY += ROW_HEIGHT;
            }
        }

        if (!details.isEmpty()) {
            int separatorY = rowY + 2;
            fillRoundedRect(graphics, x + 5, separatorY, x + PANEL_WIDTH - 5,
                    separatorY + 1, 0x664C5870, 1);
            int detailY = separatorY + 3;
            for (String detail : details) {
                graphics.drawString(client.font,
                        trimToWidth(client, detail, PANEL_WIDTH - 10),
                        x + 5, detailY, theme.muted(), true);
                detailY += ROW_HEIGHT;
            }
        }
    }

    private static String categoryTitle(String id) {
        return switch (id) {
            case "combat" -> "COMBAT";
            case "misc" -> "MISC";
            case "donut" -> "DONUT";
            case "render" -> "RENDER";
            case "client" -> "CLIENT";
            case "world" -> "WORLD";
            default -> id.toUpperCase(Locale.ROOT);
        };
    }

    private static int categoryAccent(String id) {
        return switch (id) {
            case "combat" -> 0xFFFF657A;
            case "misc" -> 0xFF62D9A1;
            case "donut" -> 0xFFFFB45C;
            case "render" -> 0xFFB28AFF;
            case "client" -> 0xFF75D6E8;
            case "world" -> 0xFFE7D16C;
            default -> AmethystFinderUiConfig.theme().accent();
        };
    }

    private static void fillRoundedRect(GuiGraphics graphics, int left, int top,
                                        int right, int bottom, int color, int radius) {
        if (right <= left || bottom <= top) return;
        int r = Math.max(0, Math.min(radius, Math.min((right - left) / 2, (bottom - top) / 2)));
        if (r == 0) {
            graphics.fill(left, top, right, bottom, color);
            return;
        }
        graphics.fill(left, top + r, right, bottom - r, color);
        for (int row = 0; row < r; row++) {
            double offset = r - row - 0.5;
            int inset = (int) Math.ceil(r - Math.sqrt(r * r - offset * offset));
            graphics.fill(left + inset, top + row, right - inset, top + row + 1, color);
            graphics.fill(left + inset, bottom - row - 1, right - inset, bottom - row, color);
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

    static List<ModuleEntry> modules(String id) {
        Minecraft client = Minecraft.getInstance();
        return switch (id) {
            case "combat" -> List.of(
                    new ModuleEntry("combat_master", "Combat Switch", CombatMasterSwitch.isEnabled()),
                    new ModuleEntry("combat_hud", "Combat HUD", CombatMasterSwitch.isEnabled() && AmethystFinderPvpToolkitScreen.isHudEnabled()),
                    new ModuleEntry("auto_totem", "Auto Totem", CombatMasterSwitch.isEnabled() && AutoTotem.isEnabled()),
                    new ModuleEntry("auto_crystal", "Auto Crystal", CombatMasterSwitch.isEnabled() && AutoCrystalModules.isEnabled()),
                    new ModuleEntry("auto_anchor", "Auto Anchor", CombatMasterSwitch.isEnabled() && AutoAnchorMacro.isEnabled()),
                    new ModuleEntry("spectator_alerts", "Spectator Alerts", CombatMasterSwitch.isEnabled() && AntiSpectatorMonitor.areAlertsEnabled()),
                    new ModuleEntry("player_radar", "Player Radar", CombatMasterSwitch.isEnabled() && CombatAssistModules.isPlayerRadarEnabled()),
                    new ModuleEntry("shield_breaker", "Shield Breaker", CombatMasterSwitch.isEnabled() && AutoShieldBreaker.isEnabled()),
                    new ModuleEntry("surround", "Surround", CombatMasterSwitch.isEnabled() && CombatModules.isSurroundEnabled()),
                    new ModuleEntry("block_refill", "Block Refill", CombatMasterSwitch.isEnabled() && AutoRefill.isEnabled()),
                    new ModuleEntry("low_health_alerts", "Low Health Alerts",
                            CombatMasterSwitch.isEnabled() && CombatAssistModules.isLowHealthAlertsEnabled())
            );
            case "misc" -> List.of(
                    new ModuleEntry("auto_sprint", "Auto Sprint", CombatAssistModules.isAutoSprintEnabled()),
                    new ModuleEntry("auto_firework", "Auto Firework", UtilityAutomationModules.isAutoFireworkEnabled()),
                    new ModuleEntry("zoom", "Zoom", ClientExtrasModules.isZoomEnabled()),
                    new ModuleEntry("auto_mine", "Auto Mine", UtilityAutomationModules.isAutoMineEnabled()),
                    new ModuleEntry("auto_tool", "Auto Tool", UtilityAutomationModules.isAutoToolEnabled()),
                    new ModuleEntry("auto_eat", "Auto Eat", UtilityAutomationModules.isAutoEatEnabled()),
                    new ModuleEntry("macro", "Macro", MacroModule.isEnabled()),
                    new ModuleEntry("fly", "Fly", FlyModules.isEnabled()),
                    new ModuleEntry("boat_fly", "Boat Fly", BoatFlyModules.isEnabled()),
                    new ModuleEntry("elytra_swap", "Elytra Swap", MovementSwapModules.isElytraEquipped(client)),
                    new ModuleEntry("key_pearl", "Key Pearl", UtilityAutomationModules.hasEnderPearl(client))
            );
            case "donut" -> List.of(
                    new ModuleEntry("auto_tpa", "Auto TPA", ServerAutomationModules.isAutoTpaEnabled()),
                    new ModuleEntry("auto_relog", "Auto Relog", AutoRelogModules.isEnabled()),
                    new ModuleEntry("board", "Player Board", PlayerBoardScreen.isOpen()),
                    new ModuleEntry("storage_esp", "Storage ESP", BaseFinderModules.isStorageEspEnabled()),
                    new ModuleEntry("base_clues", "Base Clues ESP", BaseFinderModules.isBaseCluesEnabled()),
                    new ModuleEntry("advanced_base_clues", "Advanced Clues", BaseFinderModules.isAdvancedCluesEnabled()),
                    new ModuleEntry("storage_hud", "Storage HUD", BaseFinderModules.isHudEnabled()),
                    new ModuleEntry("netherite_finder", "Netherite Finder", SearchPresetModules.isNetheriteFinderEnabled()),
                    new ModuleEntry("light_finder", "Light Finder", SearchPresetModules.isLightFinderEnabled()),
                    new ModuleEntry("sus_chunk", "Sus Chunk Finder", SusChunkFinderConfig.isEnabled()),
                    new ModuleEntry("container_sound_hunt", "Container Sounds", SoundFinderConfig.isModuleEnabled())
            );
            case "render" -> List.of(
                    new ModuleEntry("player_esp", "Player ESP", ReconModules.isPlayerEspEnabled()),
                    new ModuleEntry("mob_esp", "Mob ESP", ReconModules.isMobEspEnabled()),
                    new ModuleEntry("player_tracers", "Player Tracers", ReconModules.isTracersEnabled()),
                    new ModuleEntry("block_esp", "Block ESP", BlockEspConfig.isModuleEnabled()),
                    new ModuleEntry("fullbright", "Fullbright", FullbrightModules.isEnabled()),
                    new ModuleEntry("sound_finder", "Sound Finder", SoundFinderConfig.isModuleEnabled())
            );
            case "client" -> List.of(
                    new ModuleEntry("shadow_client", "Shadow Scanning", AmethystFinderConfig.isEnabled()),
                    new ModuleEntry("minimap", "Minimap", AmethystFinderUiConfig.isMinimapEnabled()),
                    new ModuleEntry("name_protect", "Name Protect", ReconModules.isNameProtectEnabled()),
                    new ModuleEntry("local_identity", "Local Name & Skin",
                            LocalIdentityModules.hasNickname() || LocalIdentityModules.hasSkinSource()),
                    new ModuleEntry("freecam", "Freecam", FreecamModules.isEnabled()),
                    new ModuleEntry("free_look", "Free Look", FreeLookModules.isEnabled()),
                    new ModuleEntry("coordinates_hud", "Coordinates HUD", ClientExtrasModules.isCoordinatesHudEnabled()),
                    new ModuleEntry("armour_hud", "Armour HUD", ClientExtrasModules.isArmourHudEnabled()),
                    new ModuleEntry("totem_counter", "Totem Counter", ClientExtrasModules.isTotemCounterEnabled()),
                    new ModuleEntry("threat_counter", "Threat Counter", ClientExtrasModules.isThreatCounterEnabled()),
                    new ModuleEntry("network_hud", "Network HUD", ClientExtrasModules.isNetworkHudEnabled()),
                    new ModuleEntry("target_hunter", "Player Tracker", TargetHunterModules.isEnabled())
            );
            case "world" -> List.of(
                    new ModuleEntry("amethyst_scanner", "Amethyst Scanner", AmethystFinderConfig.isEnabled()),
                    new ModuleEntry("surface_markers", "Surface Markers", AmethystFinderConfig.areMarkersVisible()),
                    new ModuleEntry("custom_sky", "Custom Sky", WorldVisualModules.isSkyEnabled()),
                    new ModuleEntry("custom_lighting", "Custom Lighting", WorldVisualModules.isLightingEnabled())
            );
            default -> List.of();
        };
    }

    public record ModuleHit(String category, ModuleEntry module) {}

    public static ModuleHit moduleAt(double mouseX, double mouseY,
                                     int screenWidth, int screenHeight, Minecraft client) {
        for (String category : CATEGORY_IDS) {
            int x = panelX(category, screenWidth, screenHeight, client);
            int y = panelY(category, screenWidth, screenHeight, client);
            List<ModuleEntry> entries = modules(category);
            for (int i = 0; i < entries.size(); i++) {
                int rowY = y + moduleRowY(category, i);
                if (mouseX >= x + 2 && mouseX < x + PANEL_WIDTH - 2
                        && mouseY >= rowY - 1 && mouseY <= rowY + ROW_HEIGHT) {
                    return new ModuleHit(category, entries.get(i));
                }
            }
        }
        return null;
    }

    private static boolean settingIsInteractive(String id, int index) {
        if (index == customSettingsCount(id)) return true;
        return switch (id) {
            case "auto_totem" -> index < 2;
            case "freecam" -> true;
            case "boat_fly", "free_look" -> true;
            case "fly", "player_radar", "spectator_alerts", "surround", "block_refill",
                    "auto_crystal", "auto_anchor", "macro", "player_esp", "mob_esp", "block_esp",
                    "sus_chunk", "local_identity", "auto_relog", "low_health_alerts",
                    "custom_sky", "custom_lighting", "target_hunter", "auto_sprint",
                    "auto_firework", "zoom", "auto_mine", "auto_tool", "auto_eat", "auto_tpa",
                    "coordinates_hud", "armour_hud", "totem_counter", "threat_counter",
                    "storage_hud", "sound_finder", "container_sound_hunt" -> true;
            default -> false;
        };
    }

    private static String onOff(boolean value) {
        return value ? "ON" : "OFF";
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
            case "donut" -> {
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
                if (TargetHunterModules.isEnabled()) {
                    lines.add("Tracker: " + TargetHunterModules.getTargetStatus(client));
                    lines.add(TargetHunterModules.getTargetMode().label()
                            + " | " + TargetHunterModules.getRange() + " blocks");
                }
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
