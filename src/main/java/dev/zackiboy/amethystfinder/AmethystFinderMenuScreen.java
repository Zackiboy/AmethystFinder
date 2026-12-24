package dev.zackiboy.amethystfinder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.IdentityHashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;

/**
 * Single-window ClickGUI. Every setting is controlled from category tabs inside
 * this screen; module controls never navigate to another module screen.
 */
public final class AmethystFinderMenuScreen extends Screen {
    private static final String[] CATEGORIES = {
            "Combat", "Misc", "Base Finding", "Render", "Client"
    };
    private static final int BLOCK_PAGE_SIZE = 6;
    private static final int SOUND_PAGE_SIZE = 6;
    private static final int[] BLOCK_COLOURS = {
            0xFFFF55CC, 0xFF55DDFF, 0xFF66E08A, 0xFFFFB454, 0xFFAA88FF, 0xFFFFFFFF
    };
    private static final List<BlockEntry> ALL_BLOCKS = loadBlocks();

    private final Screen parent;
    private final String category;
    private final int blockPage;
    private final int soundPage;
    private final Map<Button, String> buttonLabels = new IdentityHashMap<>();
    private static String expandedModuleId = "";
    private static String pendingKeybindId;

    public static void openModuleSettings(Screen parent, String categoryId, String moduleId) {
        String category = switch (categoryId) {
            case "base_finding" -> "Base Finding";
            default -> categoryId.substring(0, 1).toUpperCase(Locale.ROOT) + categoryId.substring(1);
        };
        expandedModuleId = moduleId;
        Minecraft.getInstance().setScreen(new AmethystFinderMenuScreen(parent, category, 0, 0));
    }

    public static void openCategory(Screen parent, String category) {
        expandedModuleId = "";
        Minecraft.getInstance().setScreen(new AmethystFinderMenuScreen(parent, category, 0, 0));
    }

    public AmethystFinderMenuScreen() {
        this(null, "Combat", 0, 0);
    }

    public AmethystFinderMenuScreen(Screen parent) {
        this(parent, "Combat", 0, 0);
    }

    private AmethystFinderMenuScreen(Screen parent, String category, int blockPage, int soundPage) {
        super(Component.literal("Shadow Client Module Settings"));
        this.parent = parent;
        this.category = category;
        this.blockPage = Math.max(0, blockPage);
        this.soundPage = Math.max(0, soundPage);
    }

    private static List<BlockEntry> loadBlocks() {
        List<BlockEntry> result = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            result.add(new BlockEntry(block, BuiltInRegistries.BLOCK.getKey(block).toString()));
        }
        result.sort(Comparator.comparing(BlockEntry::id));
        return List.copyOf(result);
    }

    private void switchTo(String nextCategory) {
        AmethystFinderNavigator.open(() ->
                new AmethystFinderMenuScreen(parent, nextCategory, blockPage, soundPage));
    }

    private <T extends Button> T addTextButton(T button) {
        // Buttons remain fully interactive, but Minecraft receives an empty
        // label so it cannot draw a second copy over our own text.
        buttonLabels.put(button, button.getMessage().getString());
        button.setMessage(Component.empty());
        button.setAlpha(0.0f);
        return addRenderableWidget(button);
    }

    @Override
    protected void init() {
        buttonLabels.clear();

        // Five compact category tabs in one horizontal row.
        int contentWidth = Math.max(1, Math.min(960, this.width - 40));
        int contentX = (this.width - contentWidth) / 2;
        int tabColumns = CATEGORIES.length;
        int tabGap = 8;
        int tabWidth = Math.max(1, (contentWidth - (tabColumns - 1) * tabGap) / tabColumns);
        for (int i = 0; i < CATEGORIES.length; i++) {
            String item = CATEGORIES[i];
            int tabX = contentX + i * (tabWidth + tabGap);
            addTextButton(Button.builder(Component.literal(item), button -> switchTo(item))
                    .bounds(tabX, 42, tabWidth, 18).build());
        }

        addTextButton(Button.builder(Component.literal("Edit HUD Layout  [Y]"),
                button -> Minecraft.getInstance().setScreen(new AmethystFinderHudLayoutScreen()))
                .bounds(contentX, 68, 150, 18).build());
        int rowY = 98;
        int maxRows = switch (category) {
            case "Base Finding" -> 7;
            case "Render" -> 7;
            case "Combat" -> 8;
            case "Misc" -> 10;
            default -> 3;
        };
        int rowStep = Math.max(23, Math.min(32,
                (this.height - rowY - 68) / Math.max(1, maxRows - 1)));
        int halfWidth = Math.max(1, (contentWidth - 16) / 2);

        switch (category) {
            case "Combat" -> initCombat(contentX, rowY, halfWidth, rowStep);
            case "Misc" -> initMisc(contentX, rowY, halfWidth, rowStep);
            case "Base Finding" -> initBases(contentX, rowY, halfWidth, rowStep);
            case "Render" -> initRender(contentX, rowY, halfWidth, rowStep);
            case "Client" -> initClient(contentX, rowY, halfWidth, rowStep);
            default -> initCombat(contentX, rowY, halfWidth, rowStep);
        }

        addTextButton(Button.builder(Component.literal("Close  [ESC]"),
                button -> Minecraft.getInstance().setScreen(parent))
                .bounds(contentX + contentWidth - 102, this.height - 31, 102, 18).build());
    }

    private void initHome(int x, int y, int w, int step) {
        addToggle("Shadow Client", AmethystFinderConfig.isEnabled(), x, y, w,
                () -> AmethystFinderConfig.setEnabled(!AmethystFinderConfig.isEnabled()));
        addToggle("Surface Markers", AmethystFinderConfig.areMarkersVisible(), x + w + 12, y, w,
                () -> AmethystFinderConfig.setMarkersVisible(!AmethystFinderConfig.areMarkersVisible()));
        addToggle("Combat HUD", AmethystFinderPvpToolkitScreen.isHudEnabled(), x, y + step, w,
                AmethystFinderPvpToolkitScreen::toggleHud);
        addToggle("Minimap", AmethystFinderUiConfig.isMinimapEnabled(), x + w + 12, y + step, w,
                AmethystFinderUiConfig::toggleMinimap);
        addToggle("Auto Totem", AutoTotem.isEnabled(), x, y + step * 2, w,
                () -> AutoTotem.setEnabled(!AutoTotem.isEnabled()));
        addToggle("Spectator Alerts", AntiSpectatorMonitor.areAlertsEnabled(), x + w + 12, y + step * 2, w,
                AntiSpectatorMonitor::toggleAlerts);
    }

    private void initCombat(int x, int y, int w, int step) {
        int width = this.width - 52;
        int cursor = y;
        addToggle("COMBAT MASTER SWITCH [" + AmethystFinderKeybinds.combatMasterName() + "]",
                CombatMasterSwitch.isEnabled(), x, cursor, width,
                () -> CombatMasterSwitch.toggle(Minecraft.getInstance()));
        cursor += 24;

        cursor = addModuleRow("combat_hud", "Combat HUD",
                AmethystFinderPvpToolkitScreen.isHudEnabled(),
                AmethystFinderPvpToolkitScreen::toggleHud, x, cursor, width,
                (sx, sy, sw) -> {
                    addToggle("Show crosshair target", AmethystFinderPvpToolkitScreen.isShowTargetDetails(),
                            sx, sy, sw, AmethystFinderPvpToolkitScreen::toggleTargetDetails);
                    return sy + 26;
                });

        cursor = addModuleRow("auto_totem", "Auto Totem", AutoTotem.isEnabled(),
                () -> AutoTotem.setEnabled(!AutoTotem.isEnabled()), x, cursor, width,
                (sx, sy, sw) -> {
                    addAction("Health threshold: " + AutoTotem.getThreshold() + " HP",
                            sx, sy, sw, AutoTotem::cycleThreshold);
                    addAction("Swap delay: " + AutoTotem.getSwapDelayTicks() + " ticks",
                            sx + sw / 2 + 4, sy, sw / 2 - 4, AutoTotem::cycleSwapDelayTicks);
                    return sy + 26;
                });

        cursor = addModuleRow("spectator_alerts", "Spectator Alerts",
                AntiSpectatorMonitor.areAlertsEnabled(), AntiSpectatorMonitor::toggleAlerts,
                x, cursor, width, (sx, sy, sw) -> {
                    addAction("Detection radius: " + AntiSpectatorMonitor.getRadius() + " blocks",
                            sx, sy, sw, AntiSpectatorMonitor::cycleRadius);
                    return sy + 26;
                });

        cursor = addModuleRow("player_radar", "Player Radar",
                CombatAssistModules.isPlayerRadarEnabled(),
                () -> CombatAssistModules.setPlayerRadarEnabled(!CombatAssistModules.isPlayerRadarEnabled()),
                x, cursor, width, (sx, sy, sw) -> {
                    addAction("Radar range: " + CombatAssistModules.getRadarRange() + " blocks",
                            sx, sy, sw, CombatAssistModules::cycleRadarRange);
                    return sy + 26;
                });

        cursor = addModuleRow("low_health_alerts", "Low Health Alerts",
                CombatAssistModules.isLowHealthAlertsEnabled(),
                CombatAssistModules::toggleLowHealthAlerts, x, cursor, width, (sx, sy, sw) -> {
                    addAction("Alert threshold: " + CombatAssistModules.getLowHealthThreshold() + " HP",
                            sx, sy, sw, CombatAssistModules::cycleLowHealthThreshold);
                    return sy + 26;
                });

        cursor = addModuleRow("target_hunter", "Target Hunter",
                TargetHunterModules.isEnabled(), TargetHunterModules::toggle, x, cursor, width, (sx, sy, sw) -> {
                    addAction("Detection range: " + TargetHunterModules.getRange() + " blocks",
                            sx, sy, sw, TargetHunterModules::cycleRange);
                    return sy + 26;
                });

        cursor = addModuleRow("shield_breaker", "Auto Shield Breaker",
                AutoShieldBreaker.isEnabled(), AutoShieldBreaker::toggleEnabled,
                x, cursor, width, (sx, sy, sw) -> sy);

        cursor = addModuleRow("surround", "Surround", CombatModules.isSurroundEnabled(),
                () -> CombatModules.setSurroundEnabled(!CombatModules.isSurroundEnabled()),
                x, cursor, width, (sx, sy, sw) -> {
                    addAction("Placement delay: " + CombatModules.getActionDelayTicks() + " ticks",
                            sx, sy, sw, CombatModules::cycleActionDelayTicks);
                    return sy + 26;
                });

        addModuleRow("block_refill", "Block Refill", AutoRefill.isEnabled(),
                () -> AutoRefill.setEnabled(!AutoRefill.isEnabled()),
                x, cursor, width, (sx, sy, sw) -> {
                    addAction("Refill when stack is at or below: " + AutoRefill.getThreshold(),
                            sx, sy, sw, AutoRefill::cycleThreshold);
                    return sy + 26;
                });
    }

    private void initBases(int x, int y, int w, int step) {
        int width = this.width - 52;
        int cursor = y;
        cursor = addModuleRow("storage_esp", "Storage ESP",
                BaseFinderModules.isStorageEspEnabled(), BaseFinderModules::toggleStorageEsp,
                x, cursor, width, (sx, sy, sw) -> {
                    addAction("Rescan loaded chunks", sx, sy, sw,
                            BlockEspScanner::rescanLoadedChunks);
                    return addIdFilterControls(sx, sy + 26, sw, BaseFinderModules.getStorageIds());
                });

        cursor = addModuleRow("base_clues", "Base Clues ESP",
                BaseFinderModules.isBaseCluesEnabled(), BaseFinderModules::toggleBaseClues,
                x, cursor, width, (sx, sy, sw) ->
                        addIdFilterControls(sx, sy, sw, BaseFinderModules.getBaseClueIds()));

        cursor = addModuleRow("advanced_base_clues", "Advanced Base Clues",
                BaseFinderModules.isAdvancedCluesEnabled(), BaseFinderModules::toggleAdvancedClues,
                x, cursor, width, (sx, sy, sw) ->
                        addIdFilterControls(sx, sy, sw, BaseFinderModules.getAdvancedClueIds()));

        cursor = addModuleRow("storage_hud", "Storage HUD",
                BaseFinderModules.isHudEnabled(), BaseFinderModules::toggleHud,
                x, cursor, width, (sx, sy, sw) -> {
                    addToggle("Show storage and clue counts", BaseFinderModules.isHudShowCounts(),
                            sx, sy, sw / 2 - 4, BaseFinderModules::toggleHudShowCounts);
                    addToggle("Show nearest coordinates", BaseFinderModules.isHudShowNearest(),
                            sx + sw / 2 + 4, sy, sw / 2 - 4, BaseFinderModules::toggleHudShowNearest);
                    addAction("HUD refresh: " + BaseFinderModules.getHudRefreshTicks() + " ticks",
                            sx, sy + 26, sw, BaseFinderModules::cycleHudRefreshTicks);
                    return sy + 52;
                });

        cursor = addModuleRow("sus_chunk", "Sus Chunk Finder",
                SusChunkFinderConfig.isEnabled(),
                () -> SusChunkFinderConfig.setEnabled(!SusChunkFinderConfig.isEnabled()),
                x, cursor, width, (sx, sy, sw) -> {
                    addAction("Minimum base evidence: " + SusChunkFinderConfig.getMinimumCount(),
                            sx, sy, sw, SusChunkFinderConfig::cycleMinimumCount);
                    addToggle("Chests", SusChunkFinderConfig.isChestsEnabled(),
                            sx, sy + 26, sw / 2 - 4, SusChunkFinderConfig::toggleChests);
                    addToggle("Barrels", SusChunkFinderConfig.isBarrelsEnabled(),
                            sx + sw / 2 + 4, sy + 26, sw / 2 - 4, SusChunkFinderConfig::toggleBarrels);
                    addToggle("Hoppers", SusChunkFinderConfig.isHoppersEnabled(),
                            sx, sy + 52, sw / 2 - 4, SusChunkFinderConfig::toggleHoppers);
                    addToggle("Shulkers", SusChunkFinderConfig.isShulkersEnabled(),
                            sx + sw / 2 + 4, sy + 52, sw / 2 - 4, SusChunkFinderConfig::toggleShulkers);
                    addToggle("Ender chests", SusChunkFinderConfig.isEnderChestsEnabled(),
                            sx, sy + 78, sw / 2 - 4, SusChunkFinderConfig::toggleEnderChests);
                    addAction("Marker colour", sx + sw / 2 + 4, sy + 78, sw / 2 - 4,
                            SusChunkFinderConfig::cycleMarkerColour);
                    addToggle("Dispensers", SusChunkFinderConfig.isDispensersEnabled(),
                            sx, sy + 104, sw / 2 - 4, SusChunkFinderConfig::toggleDispensers);
                    addToggle("Droppers", SusChunkFinderConfig.isDroppersEnabled(),
                            sx + sw / 2 + 4, sy + 104, sw / 2 - 4, SusChunkFinderConfig::toggleDroppers);
                    addAction("Rescan interval: " + SusChunkFinderConfig.getRescanIntervalTicks() + " ticks",
                            sx, sy + 130, sw, SusChunkFinderConfig::cycleRescanIntervalTicks);
                    addToggle("Workstations", SusChunkFinderConfig.isWorkstationsEnabled(),
                            sx, sy + 156, sw / 2 - 4, SusChunkFinderConfig::toggleWorkstations);
                    addToggle("Redstone", SusChunkFinderConfig.isRedstoneEnabled(),
                            sx + sw / 2 + 4, sy + 156, sw / 2 - 4, SusChunkFinderConfig::toggleRedstone);
                    addToggle("Artificial lights", SusChunkFinderConfig.isArtificialLightsEnabled(),
                            sx, sy + 182, sw / 2 - 4, SusChunkFinderConfig::toggleArtificialLights);
                    addToggle("Tunnel shapes", SusChunkFinderConfig.isTunnelEvidenceEnabled(),
                            sx + sw / 2 + 4, sy + 182, sw / 2 - 4, SusChunkFinderConfig::toggleTunnelEvidence);
                    return sy + 208;
                });

        addModuleRow("container_sound_hunt", "Container Sound Hunt",
                SoundFinderConfig.isModuleEnabled(), SoundFinderConfig::toggleModuleEnabled,
                x, cursor, width, (sx, sy, sw) -> {
                    addAction("Apply container sound preset", sx, sy, sw / 2 - 4,
                            () -> SoundFinderConfig.applyPreset(SoundFinderConfig.Preset.CONTAINERS));
                    addAction("Clear sound markers", sx + sw / 2 + 4, sy, sw / 2 - 4,
                            SoundFinderTracker::clear);
                    return addSoundFilterControls(sx, sy + 26, sw);
                });
    }

    private void initMisc(int x, int y, int w, int step) {
        int width = this.width - 52;
        int cursor = y;
        cursor = addModuleRow("fly", "Fly",
                FlyModules.isEnabled(), () -> FlyModules.toggle(Minecraft.getInstance()),
                x, cursor, width, (sx, sy, sw) -> {
                    addAction("Flight speed: " + FlyModules.getSpeedLabel(),
                            sx, sy, sw, FlyModules::cycleSpeed);
                    return sy + 26;
                });

        cursor = addModuleRow("boat_fly", "Boat Fly",
                BoatFlyModules.isEnabled(), () -> BoatFlyModules.toggle(Minecraft.getInstance()),
                x, cursor, width, (sx, sy, sw) -> {
                    addAction("Boat speed: " + BoatFlyModules.getSpeedLabel(),
                            sx, sy, sw, BoatFlyModules::cycleSpeed);
                    addToggle("No Clip", BoatFlyModules.isNoClip(),
                            sx, sy + 26, sw, BoatFlyModules::toggleNoClip);
                    return sy + 52;
                });

        cursor = addModuleRow("auto_sprint", "Auto Sprint",
                CombatAssistModules.isAutoSprintEnabled(),
                () -> CombatAssistModules.setAutoSprintEnabled(!CombatAssistModules.isAutoSprintEnabled()),
                x, cursor, width, (sx, sy, sw) -> {
                    addToggle("Only sprint while grounded", CombatAssistModules.isSprintOnlyOnGround(),
                            sx, sy, sw, CombatAssistModules::toggleSprintOnlyOnGround);
                    return sy + 26;
                });

        cursor = addModuleRow("auto_firework", "Auto Firework",
                UtilityAutomationModules.isAutoFireworkEnabled(),
                UtilityAutomationModules::toggleAutoFirework, x, cursor, width,
                (sx, sy, sw) -> {
                    addAction("Firework cooldown: " + UtilityAutomationModules.getFireworkCooldownTicks() + " ticks",
                            sx, sy, sw, UtilityAutomationModules::cycleFireworkCooldownTicks);
                    return sy + 26;
                });

        cursor = addModuleRow("zoom", "Zoom", ClientExtrasModules.isZoomEnabled(),
                () -> ClientExtrasModules.toggleZoom(Minecraft.getInstance()),
                x, cursor, width, (sx, sy, sw) -> {
                    addAction("Zoom field of view: " + ClientExtrasModules.getZoomFov(),
                            sx, sy, sw, ClientExtrasModules::cycleZoomFov);
                    return sy + 26;
                });

        cursor = addModuleRow("auto_mine", "Auto Mine",
                UtilityAutomationModules.isAutoMineEnabled(), UtilityAutomationModules::toggleAutoMine,
                x, cursor, width, (sx, sy, sw) -> {
                    addAction("Mining update interval: " + UtilityAutomationModules.getMineIntervalTicks() + " ticks",
                            sx, sy, sw, UtilityAutomationModules::cycleMineIntervalTicks);
                    return sy + 26;
                });

        cursor = addModuleRow("auto_tool", "Auto Tool",
                UtilityAutomationModules.isAutoToolEnabled(), UtilityAutomationModules::toggleAutoTool,
                x, cursor, width, (sx, sy, sw) -> {
                    addToggle("Prefer the correct tool for drops", UtilityAutomationModules.isPreferCorrectTool(),
                            sx, sy, sw, UtilityAutomationModules::togglePreferCorrectTool);
                    return sy + 26;
                });

        cursor = addModuleRow("auto_eat", "Auto Eat",
                UtilityAutomationModules.isAutoEatEnabled(), UtilityAutomationModules::toggleAutoEat,
                x, cursor, width, (sx, sy, sw) -> {
                    addAction("Eat at hunger: " + UtilityAutomationModules.getEatAtHunger(),
                            sx, sy, sw, UtilityAutomationModules::cycleEatAtHunger);
                    return sy + 26;
                });

        cursor = addModuleRow("auto_tpa", "Auto TPA to crosshair player",
                ServerAutomationModules.isAutoTpaEnabled(), ServerAutomationModules::toggleAutoTpa,
                x, cursor, width, (sx, sy, sw) -> {
                    addAction("Request cooldown: " + ServerAutomationModules.getCooldownTicks() + " ticks",
                            sx, sy, sw, ServerAutomationModules::cycleCooldownTicks);
                    return sy + 26;
                });

        addModuleRow("board", "Board", PlayerBoardScreen.isOpen(), () -> {},
                x, cursor, width, (sx, sy, sw) -> {
                    addTextButton(Button.builder(Component.literal("Open player board"),
                            button -> Minecraft.getInstance().setScreen(new PlayerBoardScreen(parent)))
                            .bounds(sx, sy, sw, 22).build());
                    return sy + 26;
                });
    }

    private void initRender(int x, int y, int w, int step) {
        int width = this.width - 52;
        int cursor = y;
        cursor = addModuleRow("player_esp", "Player ESP",
                ReconModules.isPlayerEspEnabled(), ReconModules::togglePlayerEsp,
                x, cursor, width, (sx, sy, sw) -> {
                    addAction("ESP colour: " + ReconModules.getEspColourName(),
                            sx, sy, sw, ReconModules::cycleEspColour);
                    return sy + 26;
                });

        cursor = addModuleRow("player_tracers", "Player Tracers",
                ReconModules.isTracersEnabled(), ReconModules::toggleTracers,
                x, cursor, width, (sx, sy, sw) -> {
                    addAction("Tracer colour: " + ReconModules.getTracerColourName(),
                            sx, sy, sw, ReconModules::cycleTracerColour);
                    return sy + 26;
                });

        cursor = addModuleRow("mob_esp", "Mob ESP",
                ReconModules.isMobEspEnabled(), ReconModules::toggleMobEsp,
                x, cursor, width, (sx, sy, sw) -> {
                    addToggle("Show mob name labels", ReconModules.areMobLabelsEnabled(),
                            sx, sy, sw, ReconModules::toggleMobLabels);
                    return sy + 26;
                });

        cursor = addModuleRow("amethyst_scanner", "Amethyst Scanner",
                AmethystFinderConfig.isEnabled(),
                () -> AmethystFinderConfig.setEnabled(!AmethystFinderConfig.isEnabled()),
                x, cursor, width, (sx, sy, sw) -> {
                    addToggle("Fully grown clusters", AmethystFinderConfig.isFullyGrownEnabled(),
                            sx, sy, sw / 2 - 4, AmethystFinderConfig::toggleFullyGrown);
                    addToggle("Large buds", AmethystFinderConfig.isLargeBudEnabled(),
                            sx + sw / 2 + 4, sy, sw / 2 - 4, AmethystFinderConfig::toggleLargeBud);
                    addToggle("Medium buds", AmethystFinderConfig.isMediumBudEnabled(),
                            sx, sy + 26, sw / 2 - 4, AmethystFinderConfig::toggleMediumBud);
                    addToggle("Small buds", AmethystFinderConfig.isSmallBudEnabled(),
                            sx + sw / 2 + 4, sy + 26, sw / 2 - 4, AmethystFinderConfig::toggleSmallBud);
                    addAction("Marker colour", sx, sy + 52, sw / 2 - 4,
                            AmethystFinderConfig::cycleMarkerColor);
                    addAction("Rescan loaded chunks", sx + sw / 2 + 4, sy + 52, sw / 2 - 4,
                            AmethystChunkScanner::rescanLoadedChunks);
                    addAction("Full rescan interval: " + AmethystFinderConfig.getFullRescanIntervalTicks() + " ticks",
                            sx, sy + 78, sw, AmethystFinderConfig::cycleFullRescanInterval);
                    return sy + 104;
                });

        cursor = addModuleRow("surface_markers", "Surface Markers",
                AmethystFinderConfig.areMarkersVisible(),
                () -> AmethystFinderConfig.setMarkersVisible(!AmethystFinderConfig.areMarkersVisible()),
                x, cursor, width, (sx, sy, sw) -> {
                    addAction("Marker size: " + AmethystFinderConfig.getMarkerRadius() + " blocks",
                            sx, sy, sw, AmethystFinderConfig::cycleMarkerRadius);
                    return sy + 26;
                });

        cursor = addModuleRow("block_esp", "Block ESP",
                BlockEspConfig.isModuleEnabled(), BlockEspConfig::toggleModuleEnabled,
                x, cursor, width, (sx, sy, sw) -> {
                    addAction("Cycle enabled block colours", sx, sy, sw / 2 - 4,
                            this::cycleEnabledBlockColours);
                    addAction("Rescan loaded chunks", sx + sw / 2 + 4, sy, sw / 2 - 4,
                            BlockEspScanner::rescanLoadedChunks);
                    return addBlockFilterControls(sx, sy + 26, sw);
                });

        cursor = addModuleRow("fullbright", "Fullbright", FullbrightModules.isEnabled(),
                () -> FullbrightModules.toggle(Minecraft.getInstance()), x, cursor, width,
                (sx, sy, sw) -> sy);

        cursor = addModuleRow("custom_sky", "Custom Sky", WorldVisualModules.isSkyEnabled(),
                WorldVisualModules::toggleSky, x, cursor, width, (sx, sy, sw) -> {
                    addAction("Sky preset: " + WorldVisualModules.getSkyPresetName(),
                            sx, sy, sw, WorldVisualModules::cycleSkyPreset);
                    return sy + 26;
                });

        cursor = addModuleRow("custom_lighting", "Custom Lighting", WorldVisualModules.isLightingEnabled(),
                WorldVisualModules::toggleLighting, x, cursor, width, (sx, sy, sw) -> {
                    addAction("Lighting preset: " + WorldVisualModules.getLightingPresetName(),
                            sx, sy, sw, WorldVisualModules::cycleLightingPreset);
                    return sy + 26;
                });

        addModuleRow("sound_finder", "Sound Finder",
                SoundFinderConfig.isModuleEnabled(), SoundFinderConfig::toggleModuleEnabled,
                x, cursor, width, (sx, sy, sw) -> {
                    addAction("Container preset", sx, sy, sw / 2 - 4,
                            () -> SoundFinderConfig.applyPreset(SoundFinderConfig.Preset.CONTAINERS));
                    addAction("Interactables preset", sx + sw / 2 + 4, sy, sw / 2 - 4,
                            () -> SoundFinderConfig.applyPreset(SoundFinderConfig.Preset.INTERACTABLES));
                    addAction("Marker colour", sx, sy + 26, sw / 2 - 4,
                            SoundFinderConfig::cycleMarkerColour);
                    addAction("Lifetime: " + SoundFinderConfig.getMarkerLifetimeSeconds() + "s",
                            sx + sw / 2 + 4, sy + 26, sw / 2 - 4,
                            SoundFinderConfig::cycleMarkerLifetime);
                    addAction("Range: " + SoundFinderConfig.getMaxRenderDistance() + " blocks",
                            sx, sy + 52, sw / 2 - 4, SoundFinderConfig::cycleMaxRenderDistance);
                    addAction("Clear sound markers", sx + sw / 2 + 4, sy + 52, sw / 2 - 4,
                            SoundFinderTracker::clear);
                    return sy + 78;
                });
    }

    private int addBlockFilterControls(int x, int y, int width) {
        int pages = Math.max(1, (ALL_BLOCKS.size() + BLOCK_PAGE_SIZE - 1) / BLOCK_PAGE_SIZE);
        int page = Math.min(blockPage, pages - 1);
        int start = page * BLOCK_PAGE_SIZE;
        int end = Math.min(start + BLOCK_PAGE_SIZE, ALL_BLOCKS.size());
        int cellWidth = Math.max(1, (width - 8) / 2);

        for (int i = start; i < end; i++) {
            BlockEntry entry = ALL_BLOCKS.get(i);
            int local = i - start;
            int column = local % 2;
            int row = local / 2;
            String label = entry.block().getName().getString();
            addToggle(label, BlockEspConfig.isEnabled(entry.id()),
                    x + column * (cellWidth + 8), y + row * 24, cellWidth,
                    () -> {
                        BlockEspConfig.setEnabled(entry.id(), !BlockEspConfig.isEnabled(entry.id()));
                        BlockEspScanner.rescanLoadedChunks();
                    });
        }

        int navY = y + 3 * 24;
        addAction("Previous page", x, navY, cellWidth,
                () -> navigatePages(category, Math.max(0, page - 1), soundPage));
        addAction("Next page", x + cellWidth + 8, navY, cellWidth,
                () -> navigatePages(category, Math.min(pages - 1, page + 1), soundPage));
        return navY + 26;
    }

    private int addIdFilterControls(int x, int y, int width, List<String> ids) {
        int pages = Math.max(1, (ids.size() + BLOCK_PAGE_SIZE - 1) / BLOCK_PAGE_SIZE);
        int page = Math.min(blockPage, pages - 1);
        int start = page * BLOCK_PAGE_SIZE;
        int end = Math.min(start + BLOCK_PAGE_SIZE, ids.size());
        int cellWidth = Math.max(1, (width - 8) / 2);
        for (int i = start; i < end; i++) {
            String id = ids.get(i);
            String label = id.substring(id.indexOf(':') + 1).replace('_', ' ');
            int local = i - start;
            addToggle(label, BlockEspConfig.isEnabled(id),
                    x + (local % 2) * (cellWidth + 8), y + (local / 2) * 24,
                    cellWidth, () -> {
                        BlockEspConfig.setEnabled(id, !BlockEspConfig.isEnabled(id));
                        BlockEspScanner.rescanLoadedChunks();
                    });
        }
        int rows = (end - start + 1) / 2;
        int navY = y + rows * 24;
        addAction("Previous page", x, navY, cellWidth,
                () -> navigatePages(category, Math.max(0, page - 1), soundPage));
        addAction("Next page", x + cellWidth + 8, navY, cellWidth,
                () -> navigatePages(category, Math.min(pages - 1, page + 1), soundPage));
        return navY + 26;
    }

    private int addSoundFilterControls(int x, int y, int width) {
        List<String> ids = SoundFinderConfig.getSoundIds();
        int pages = Math.max(1, (ids.size() + SOUND_PAGE_SIZE - 1) / SOUND_PAGE_SIZE);
        int page = Math.min(soundPage, pages - 1);
        int start = page * SOUND_PAGE_SIZE;
        int end = Math.min(start + SOUND_PAGE_SIZE, ids.size());
        int cellWidth = Math.max(1, (width - 8) / 2);
        for (int i = start; i < end; i++) {
            String id = ids.get(i);
            String label = id.substring(id.indexOf(':') + 1).replace('_', ' ');
            int local = i - start;
            addToggle(label, SoundFinderConfig.isEnabled(id),
                    x + (local % 2) * (cellWidth + 8), y + (local / 2) * 24,
                    cellWidth, () -> SoundFinderConfig.setEnabled(id, !SoundFinderConfig.isEnabled(id)));
        }
        int rows = (end - start + 1) / 2;
        int navY = y + rows * 24;
        addAction("Previous sounds", x, navY, cellWidth,
                () -> navigatePages(category, blockPage, Math.max(0, page - 1)));
        addAction("Next sounds", x + cellWidth + 8, navY, cellWidth,
                () -> navigatePages(category, blockPage, Math.min(pages - 1, page + 1)));
        return navY + 26;
    }

    private void initClient(int x, int y, int w, int step) {
        int width = this.width - 52;
        int cursor = y;
        cursor = addModuleRow("shadow_client", "Shadow Client Scanning",
                AmethystFinderConfig.isEnabled(),
                () -> AmethystFinderConfig.setEnabled(!AmethystFinderConfig.isEnabled()),
                x, cursor, width, (sx, sy, sw) -> {
                    addAction("Colour theme: " + AmethystFinderUiConfig.theme().name(),
                            sx, sy, sw, AmethystFinderUiConfig::cycleTheme);
                    return sy + 26;
                });

        cursor = addModuleRow("minimap", "Minimap",
                AmethystFinderUiConfig.isMinimapEnabled(), AmethystFinderUiConfig::toggleMinimap,
                x, cursor, width, (sx, sy, sw) -> {
                    addToggle("Show player dots", AmethystFinderUiConfig.isMinimapShowEntities(),
                            sx, sy, sw, AmethystFinderUiConfig::toggleMinimapShowEntities);
                    return sy + 26;
                });

        cursor = addModuleRow("name_protect", "Name Protect (local UI)",
                ReconModules.isNameProtectEnabled(), ReconModules::toggleNameProtect,
                x, cursor, width, (sx, sy, sw) -> {
                    addAction("Your local label: " + ReconModules.getSelfLabel(),
                            sx, sy, sw, ReconModules::cycleSelfLabel);
                    return sy + 26;
                });

        addTextButton(Button.builder(Component.literal("Edit Local Name & Skin"),
                        button -> Minecraft.getInstance().setScreen(new LocalIdentityScreen(this)))
                .bounds(x, cursor, width, 22).build());
        cursor += 30;

        addTextButton(Button.builder(Component.literal("Configure Auto Relog"),
                        button -> Minecraft.getInstance().setScreen(new AutoRelogScreen(this)))
                .bounds(x, cursor, width, 22).build());
        cursor += 30;

        cursor = addModuleRow("freecam", "Freecam", FreecamModules.isEnabled(),
                () -> FreecamModules.toggle(Minecraft.getInstance()),
                x, cursor, width, (sx, sy, sw) -> {
                    addAction("Movement speed: " + FreecamModules.getSpeedLabel(),
                            sx, sy, sw, FreecamModules::cycleSpeed);
                    addToggle("No Clip", FreecamModules.isNoClip(),
                            sx, sy + 26, sw, FreecamModules::toggleNoClip);
                    addAction("Reset camera angle", sx, sy + 52, sw,
                            () -> FreecamModules.resetView(Minecraft.getInstance()));
                    return sy + 78;
                });

        cursor = addModuleRow("free_look", "Free Look", FreeLookModules.isEnabled(),
                () -> FreeLookModules.toggle(Minecraft.getInstance()),
                x, cursor, width, (sx, sy, sw) -> {
                    addAction("Camera distance: " + FreeLookModules.getDistance() + " blocks",
                            sx, sy, sw / 2 - 4, FreeLookModules::cycleDistance);
                    addToggle("Through blocks", FreeLookModules.isThroughWalls(),
                            sx + sw / 2 + 4, sy, sw / 2 - 4, FreeLookModules::toggleThroughWalls);
                    addAction("Sensitivity: " + FreeLookModules.getSensitivityLabel(),
                            sx, sy + 26, sw / 2 - 4, FreeLookModules::cycleSensitivity);
                    addToggle("Invert vertical", FreeLookModules.isInvertVertical(),
                            sx + sw / 2 + 4, sy + 26, sw / 2 - 4, FreeLookModules::toggleInvertVertical);
                    addAction("Reset camera angle", sx, sy + 52, sw,
                            () -> FreeLookModules.resetView(Minecraft.getInstance()));
                    return sy + 78;
                });

        cursor = addModuleRow("coordinates_hud", "Coordinates HUD",
                ClientExtrasModules.isCoordinatesHudEnabled(), ClientExtrasModules::toggleCoordinatesHud,
                x, cursor, width, (sx, sy, sw) -> {
                    addToggle("Show compass direction", ClientExtrasModules.isCoordinatesShowFacing(),
                            sx, sy, sw, ClientExtrasModules::toggleCoordinatesShowFacing);
                    return sy + 26;
                });

        cursor = addModuleRow("armour_hud", "Armour HUD",
                ClientExtrasModules.isArmourHudEnabled(), ClientExtrasModules::toggleArmourHud,
                x, cursor, width, (sx, sy, sw) -> {
                    addToggle("Show empty armour slots", ClientExtrasModules.isShowEmptyArmourSlots(),
                            sx, sy, sw, ClientExtrasModules::toggleShowEmptyArmourSlots);
                    return sy + 26;
                });

        cursor = addModuleRow("totem_counter", "Totem Counter",
                ClientExtrasModules.isTotemCounterEnabled(), ClientExtrasModules::toggleTotemCounter,
                x, cursor, width, (sx, sy, sw) -> {
                    addToggle("Include offhand totem", ClientExtrasModules.isTotemCounterIncludeOffhand(),
                            sx, sy, sw, ClientExtrasModules::toggleTotemCounterIncludeOffhand);
                    return sy + 26;
                });

        cursor = addModuleRow("network_hud", "Network HUD",
                ClientExtrasModules.isNetworkHudEnabled(), ClientExtrasModules::toggleNetworkHud,
                x, cursor, width, (sx, sy, sw) -> sy);

        addModuleRow("threat_counter", "Threat Counter",
                ClientExtrasModules.isThreatCounterEnabled(), ClientExtrasModules::toggleThreatCounter,
                x, cursor, width, (sx, sy, sw) -> {
                    addAction("Detection range: " + ClientExtrasModules.getThreatRange() + " blocks",
                            sx, sy, sw, ClientExtrasModules::cycleThreatRange);
                    return sy + 26;
                });
    }

    private void initMovement(int x, int y, int w, int step) {
        addToggle("Auto Sprint", CombatAssistModules.isAutoSprintEnabled(), x, y, w,
                () -> CombatAssistModules.setAutoSprintEnabled(!CombatAssistModules.isAutoSprintEnabled()));
        addToggle("Auto Firework", UtilityAutomationModules.isAutoFireworkEnabled(),
                x + w + 12, y, w, UtilityAutomationModules::toggleAutoFirework);
        addToggle("Zoom", ClientExtrasModules.isZoomEnabled(),
                x, y + step, w, () -> ClientExtrasModules.toggleZoom(Minecraft.getInstance()));
        // Pearl hotkey is rebound in Options > Controls > Shadow Client.
    }

    private void initUtility(int x, int y, int w, int step) {
        addToggle("Auto Mine", UtilityAutomationModules.isAutoMineEnabled(), x, y, w,
                UtilityAutomationModules::toggleAutoMine);
        addToggle("Auto Tool", UtilityAutomationModules.isAutoToolEnabled(),
                x + w + 12, y, w, UtilityAutomationModules::toggleAutoTool);
        addToggle("Auto Eat", UtilityAutomationModules.isAutoEatEnabled(),
                x, y + step, w, UtilityAutomationModules::toggleAutoEat);
        addAction("Eat at hunger: " + UtilityAutomationModules.getEatAtHunger(),
                x + w + 12, y + step, w, UtilityAutomationModules::cycleEatAtHunger);
        addToggle("Auto TPA to crosshair player", ServerAutomationModules.isAutoTpaEnabled(),
                x, y + step * 2, w, ServerAutomationModules::toggleAutoTpa);
    }

    private void initRecon(int x, int y, int w, int step) {
        addToggle("Player ESP", ReconModules.isPlayerEspEnabled(), x, y, w,
                ReconModules::togglePlayerEsp);
        addToggle("Player Tracers", ReconModules.isTracersEnabled(),
                x + w + 12, y, w, ReconModules::toggleTracers);
        addToggle("Name Protect (local UI)", ReconModules.isNameProtectEnabled(),
                x, y + step, w, ReconModules::toggleNameProtect);
        addAction("Save current coordinates", x + w + 12, y + step, w,
                () -> ReconModules.saveWaypoint(Minecraft.getInstance()));
        addAction("Clear waypoint", x, y + step * 2, w, ReconModules::clearWaypoint);
        addToggle("Freecam", FreecamModules.isEnabled(), x + w + 12, y + step * 2, w,
                () -> FreecamModules.toggle(Minecraft.getInstance()));
    }

    private void initWorld(int x, int y, int w, int step) {
        addToggle("Amethyst scanning", AmethystFinderConfig.isEnabled(), x, y, w,
                () -> AmethystFinderConfig.setEnabled(!AmethystFinderConfig.isEnabled()));
        addToggle("Surface markers", AmethystFinderConfig.areMarkersVisible(), x + w + 12, y, w,
                () -> AmethystFinderConfig.setMarkersVisible(!AmethystFinderConfig.areMarkersVisible()));
        addAction("Refresh Amethyst scan", x, y + step, w, AmethystChunkScanner::rescanLoadedChunks);
        addAction("Clear sound markers", x + w + 12, y + step, w, SoundFinderTracker::clear);
        addToggle("Fully grown", AmethystFinderConfig.isFullyGrownEnabled(), x, y + step * 2, w,
                AmethystFinderConfig::toggleFullyGrown);
        addToggle("Large buds", AmethystFinderConfig.isLargeBudEnabled(), x + w + 12, y + step * 2, w,
                AmethystFinderConfig::toggleLargeBud);
        addToggle("Medium buds", AmethystFinderConfig.isMediumBudEnabled(), x, y + step * 3, w,
                AmethystFinderConfig::toggleMediumBud);
        addToggle("Small buds", AmethystFinderConfig.isSmallBudEnabled(), x + w + 12, y + step * 3, w,
                AmethystFinderConfig::toggleSmallBud);
        addAction("Amethyst marker colour", x, y + step * 4, w, AmethystFinderConfig::cycleMarkerColor);
    }

    private void initBlocks(int x, int y, int contentWidth) {
        int pages = Math.max(1, (ALL_BLOCKS.size() + BLOCK_PAGE_SIZE - 1) / BLOCK_PAGE_SIZE);
        int page = Math.min(blockPage, pages - 1);
        int start = page * BLOCK_PAGE_SIZE;
        int end = Math.min(start + BLOCK_PAGE_SIZE, ALL_BLOCKS.size());
        int toggleWidth = Math.min(58, Math.max(42, contentWidth / 5));
        int colourWidth = Math.min(82, Math.max(58, contentWidth / 4));
        int colourX = x + contentWidth - colourWidth;        for (int i = start; i < end; i++) {
            BlockEntry entry = ALL_BLOCKS.get(i);
            int row = i - start;
            int rowY = y + 32 + row * 26;
            addTextButton(Button.builder(Component.literal(
                            BlockEspConfig.isEnabled(entry.id()) ? "ON" : "OFF"),
                    button -> {
                        BlockEspConfig.setEnabled(entry.id(), !BlockEspConfig.isEnabled(entry.id()));
                        BlockEspScanner.rescanLoadedChunks();
                        refresh();
                    }).bounds(x, rowY, toggleWidth, 20).build());

            addTextButton(Button.builder(Component.literal("Colour"),
                    button -> {
                        int next = nextColour(BlockEspConfig.getColor(entry.id()));
                        BlockEspConfig.setColor(entry.id(), next);
                        BlockEspScanner.rescanLoadedChunks();
                        refresh();
                    }).bounds(colourX, rowY, colourWidth, 20).build());
        }

        addTextButton(Button.builder(Component.literal("Previous"),
                button -> navigatePages(category, Math.max(0, page - 1), soundPage))
                .bounds(x, this.height - 62, 80, 20).build());
        addTextButton(Button.builder(Component.literal("Next"),
                button -> navigatePages(category, Math.min(pages - 1, page + 1), soundPage))
                .bounds(x + 86, this.height - 62, 70, 20).build());
    }

    private void initSounds(int x, int y, int contentWidth) {
        int pages = Math.max(1, (SoundFinderConfig.getSoundIds().size() + SOUND_PAGE_SIZE - 1)
                / SOUND_PAGE_SIZE);
        int page = Math.min(soundPage, pages - 1);
        int start = page * SOUND_PAGE_SIZE;
        int end = Math.min(start + SOUND_PAGE_SIZE, SoundFinderConfig.getSoundIds().size());

        int presetWidth = Math.max(1, (contentWidth - 16) / 5);
        addTextButton(Button.builder(Component.literal("Notes"),
                button -> { SoundFinderConfig.applyPreset(SoundFinderConfig.Preset.NOTE_BLOCKS); refresh(); })
                .bounds(x, 128, presetWidth, 20).build());
        addTextButton(Button.builder(Component.literal("Containers"),
                button -> { SoundFinderConfig.applyPreset(SoundFinderConfig.Preset.CONTAINERS); refresh(); })
                .bounds(x + presetWidth + 4, 128, presetWidth, 20).build());
        addTextButton(Button.builder(Component.literal("Interactables"),
                button -> { SoundFinderConfig.applyPreset(SoundFinderConfig.Preset.INTERACTABLES); refresh(); })
                .bounds(x + (presetWidth + 4) * 2, 128, presetWidth, 20).build());
        addTextButton(Button.builder(Component.literal("All"),
                button -> { SoundFinderConfig.setAll(true); refresh(); })
                .bounds(x + (presetWidth + 4) * 3, 128, presetWidth, 20).build());
        addTextButton(Button.builder(Component.literal("None"),
                button -> { SoundFinderConfig.setAll(false); refresh(); })
                .bounds(x + (presetWidth + 4) * 4, 128, presetWidth, 20).build());

        for (int i = start; i < end; i++) {
            String id = SoundFinderConfig.getSoundIds().get(i);
            int rowY = y + 32 + (i - start) * 26;
            addTextButton(Button.builder(Component.literal(
                            SoundFinderConfig.isEnabled(id) ? "ON" : "OFF"),
                    button -> {
                        SoundFinderConfig.setEnabled(id, !SoundFinderConfig.isEnabled(id));
                        refresh();
                    }).bounds(x, rowY, 54, 20).build());
        }

        int settingsY = Math.min(y + SOUND_PAGE_SIZE * 26 + 4, this.height - 90);
        int settingWidth = Math.max(1, (contentWidth - 16) / 3);
        addAction("Marker colour", x, settingsY, settingWidth,
                SoundFinderConfig::cycleMarkerColour);
        addAction("Lifetime: " + SoundFinderConfig.getMarkerLifetimeSeconds() + "s",
                x + settingWidth + 8, settingsY, settingWidth,
                SoundFinderConfig::cycleMarkerLifetime);
        addAction("Range: " + SoundFinderConfig.getMaxRenderDistance() + " blocks",
                x + (settingWidth + 8) * 2, settingsY, settingWidth,
                SoundFinderConfig::cycleMaxRenderDistance);

        addTextButton(Button.builder(Component.literal("Previous"),
                button -> navigatePages(category, blockPage, Math.max(0, page - 1)))
                .bounds(x, this.height - 62, 80, 20).build());
        addTextButton(Button.builder(Component.literal("Next"),
                button -> navigatePages(category, blockPage, Math.min(pages - 1, page + 1)))
                .bounds(x + 86, this.height - 62, 70, 20).build());
    }

    private void initVisuals(int x, int y, int w, int step) {
        addAction("Theme: " + AmethystFinderUiConfig.theme().name(), x, y, w,
                AmethystFinderUiConfig::cycleTheme);
        addToggle("Minimap", AmethystFinderUiConfig.isMinimapEnabled(), x + w + 12, y, w,
                AmethystFinderUiConfig::toggleMinimap);
        addToggle("Player dots", AmethystFinderUiConfig.isMinimapShowEntities(), x, y + step, w,
                AmethystFinderUiConfig::toggleMinimapShowEntities);
        addAction("Block ESP colour preset", x + w + 12, y + step, w, this::cycleEnabledBlockColours);
        addAction("Refresh Block ESP scan", x, y + step * 2, w,
                BlockEspScanner::rescanLoadedChunks);
        addToggle("Coordinates HUD", ClientExtrasModules.isCoordinatesHudEnabled(),
                x + w + 12, y + step * 2, w, ClientExtrasModules::toggleCoordinatesHud);
        addToggle("Armour HUD", ClientExtrasModules.isArmourHudEnabled(),
                x, y + step * 3, w, ClientExtrasModules::toggleArmourHud);
        addToggle("Totem counter", ClientExtrasModules.isTotemCounterEnabled(),
                x + w + 12, y + step * 3, w, ClientExtrasModules::toggleTotemCounter);
        addToggle("Threat counter", ClientExtrasModules.isThreatCounterEnabled(),
                x, y + step * 4, w, ClientExtrasModules::toggleThreatCounter);
    }

    private void initSettings(int x, int y, int w, int step) {
        addAction("Colour theme: " + AmethystFinderUiConfig.theme().name(), x, y, w,
                AmethystFinderUiConfig::cycleTheme);
        addToggle("Minimap", AmethystFinderUiConfig.isMinimapEnabled(), x + w + 12, y, w,
                AmethystFinderUiConfig::toggleMinimap);
        addToggle("Minimap player dots", AmethystFinderUiConfig.isMinimapShowEntities(),
                x, y + step, w, AmethystFinderUiConfig::toggleMinimapShowEntities);
    }

    @FunctionalInterface
    private interface ModuleSettings {
        int render(int x, int y, int width);
    }

    /**
     * A module row always has its own ON/OFF switch and a separate expand button.
     * Only one module is expanded at a time, keeping the one-window menu compact.
     */
    private int addModuleRow(String id, String label, boolean enabled, Runnable toggle,
                             int x, int y, int width, ModuleSettings settings) {
        int arrowWidth = 28;
        int rowWidth = Math.max(80, width - arrowWidth - 6);
        addToggle(label, enabled, x, y, rowWidth, toggle);

        boolean expanded = id.equals(expandedModuleId);
        String arrowLabel = expanded ? "COLLAPSE" : "EXPAND";
        addTextButton(Button.builder(Component.literal(arrowLabel), button -> {
                    expandedModuleId = expanded ? "" : id;
                    refresh();
                }).bounds(x + rowWidth + 6, y, arrowWidth, 18).build());

        int nextY = y + 22;
        if (expanded) {
            nextY = settings.render(x + 12, nextY, Math.max(1, width - 24));
            nextY += 4;
            String keyName = AmethystFinderKeybinds.moduleKeyName(id);
            if (keyName != null) {
                String bindLabel = id.equals(pendingKeybindId)
                        ? "Keybind: press a key (ESC cancels)"
                        : "Keybind: " + keyName + "  [click to change]";
                addAction(bindLabel, x + 12, nextY, Math.max(1, width - 24), () -> {
                    pendingKeybindId = id;
                    refresh();
                });
                nextY += 22;
            }
        }
        return nextY;
    }

    private void addToggle(String label, boolean enabled, int x, int y, int width, Runnable action) {
        addTextButton(Button.builder(Component.literal(label + ": " + (enabled ? "ON" : "OFF")),
                button -> { action.run(); refresh(); })
                .bounds(x, y, width, 18).build());
    }

    private void addAction(String label, int x, int y, int width, Runnable action) {
        addTextButton(Button.builder(Component.literal(label),
                button -> { action.run(); refresh(); })
                .bounds(x, y, width, 18).build());
    }

    private void refresh() {
        AmethystFinderNavigator.open(() ->
                new AmethystFinderMenuScreen(parent, category, blockPage, soundPage));
    }

    private void navigatePages(String nextCategory, int nextBlockPage, int nextSoundPage) {
        AmethystFinderNavigator.open(() ->
                new AmethystFinderMenuScreen(parent, nextCategory, nextBlockPage, nextSoundPage));
    }

    private int nextColour(int current) {
        for (int i = 0; i < BLOCK_COLOURS.length; i++) {
            if (BLOCK_COLOURS[i] == current) return BLOCK_COLOURS[(i + 1) % BLOCK_COLOURS.length];
        }
        return BLOCK_COLOURS[0];
    }

    private void cycleEnabledBlockColours() {
        for (BlockEntry entry : ALL_BLOCKS) {
            if (BlockEspConfig.isEnabled(entry.id())) {
                BlockEspConfig.setColor(entry.id(), nextColour(BlockEspConfig.getColor(entry.id())));
            }
        }
        BlockEspScanner.rescanLoadedChunks();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            AmethystFinderUiConfig.saveHudPositions();
            Minecraft.getInstance().setScreen(null);
            return true;
        }
        if (pendingKeybindId != null) {
            int keyCode = event.key();
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                pendingKeybindId = null;
                refresh();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                keyCode = GLFW.GLFW_KEY_UNKNOWN;
            }
            String target = pendingKeybindId;
            pendingKeybindId = null;
            AmethystFinderKeybinds.setModuleKey(target, keyCode);
            refresh();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        try {
            renderClickGui(graphics, mouseX, mouseY, partialTick);
        } catch (Throwable error) {
            AmethystFinderNavigator.showError(error);
        }
    }

    private void renderClickGui(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        AmethystFinderUiConfig.Theme theme = AmethystFinderUiConfig.theme();

        // Intentionally draw no screen-sized dimmer and no menu/content panels:
        // the Minecraft world remains visible behind the floating controls.
        graphics.drawString(this.font, "SHADOW CLIENT", 22, 12, 0xFFF4F6FC);
        graphics.drawString(this.font, "FABRIC  /  1.21.11", 22, 25, 0xFF8994A8);
        graphics.drawString(this.font, category.toUpperCase(Locale.ROOT),
                this.width - this.font.width(category.toUpperCase(Locale.ROOT)) - 22, 17,
                theme.accent());
        graphics.fill(20, 72, this.width - 20, 73, 0x557F8DA6);
        graphics.drawString(this.font, category.toUpperCase(Locale.ROOT) + "  /  MODULES",
                26, 80, theme.accentSecondary());

        graphics.drawString(this.font, "RIGHT SHIFT  MENU", 24, this.height - 27, 0xFF929BAC);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTextOnlyControls(graphics, mouseX, mouseY, theme);
    }

    /** Draw each module once, using compact Krypton-inspired rows and switch indicators. */
    private void renderTextOnlyControls(GuiGraphics graphics, int mouseX, int mouseY,
                                         AmethystFinderUiConfig.Theme theme) {
        for (var child : children()) {
            if (!(child instanceof Button button)) continue;

            int x = button.getX();
            int y = button.getY();
            int width = button.getWidth();
            int height = button.getHeight();
            String raw = buttonLabels.getOrDefault(button, "");
            boolean hovered = mouseX >= x && mouseX < x + width
                    && mouseY >= y && mouseY < y + height;
            boolean tab = y >= 40 && y < 70;
            boolean footer = raw.equals("Previous") || raw.equals("Next") || raw.startsWith("Close");
            boolean selectedTab = tab && raw.equals(category);
            boolean enabled = raw.endsWith(": ON") || raw.equals("ON");
            boolean disabled = raw.endsWith(": OFF") || raw.equals("OFF");
            boolean toggle = enabled || disabled;

            if (x < 12 || x + width > this.width - 12) continue;
            if (tab) {
                String tabText = raw;
                while (!tabText.isEmpty() && this.font.width(tabText) > width - 12) {
                    tabText = tabText.substring(0, tabText.length() - 1);
                }
                if (!tabText.equals(raw) && !tabText.isEmpty()) {
                    tabText = tabText.substring(0, Math.max(0, tabText.length() - 1)) + "…";
                }
                int textWidth = this.font.width(tabText);
                int textX = x + Math.max(5, (width - textWidth) / 2);
                graphics.drawString(this.font, tabText, textX, y + 6,
                        selectedTab ? theme.accent() : hovered ? theme.text() : 0xFFD4DAE5);
                if (selectedTab) {
                    fillRoundedRect(graphics, x + 2, y + 1, x + width - 2, y + height - 1,
                            0x334B82C9, 9);
                    fillRoundedRect(graphics, x + 12, y + height - 2,
                            x + width - 12, y + height, theme.accent(), 1);
                } else if (hovered) {
                    fillRoundedRect(graphics, x + 2, y + 1, x + width - 2, y + height - 1,
                            0x223F83D8, 9);
                }
                continue;
            }

            if (footer) {
                graphics.drawString(this.font, raw, x + 7, y + (height - 8) / 2,
                        raw.startsWith("Close") ? 0xFFFF9AA8 : theme.muted());
                continue;
            }

            if (y < 92 || y + height > this.height - 38) continue;
            // Compact pill rows use subtle surfaces and a stronger hover tint.
            fillRoundedRect(graphics, x + 2, y + 1, x + width - 2, y + height - 1,
                    hovered ? 0x4A3F83D8 : 0x182E3B52, 8);

            String label = raw;
            if (toggle && raw.contains(": ")) {
                label = raw.substring(0, raw.lastIndexOf(": "));
            } else if (raw.equals("ON") || raw.equals("OFF")
                    || raw.equals("EXPAND") || raw.equals("COLLAPSE")
                    || raw.startsWith("INFO ")) {
                label = "";
            }

            int indicatorWidth = toggle ? 30 : 10;
            int available = Math.max(8, width - indicatorWidth - 22);
            String shown = label;
            while (!shown.isEmpty() && this.font.width(shown) > available) {
                shown = shown.substring(0, shown.length() - 1);
            }
            if (!shown.equals(label) && !shown.isEmpty()) {
                shown = shown.substring(0, Math.max(0, shown.length() - 1)) + "…";
            }
            graphics.drawString(this.font, shown, x + 9, y + (height - 8) / 2,
                    toggle && enabled ? 0xFF9DC8FF : hovered ? theme.text() : 0xFFD5DCE8);

            if (toggle) {
                int sx = x + width - 39;
                int sy = y + (height - 12) / 2;
                fillRoundedRect(graphics, sx, sy, sx + 30, sy + 12,
                        enabled ? 0xFF3F83D8 : 0xFF3A414E, 7);
                int dotX = enabled ? sx + 21 : sx + 3;
                fillRoundedRect(graphics, dotX, sy + 2, dotX + 8, sy + 10,
                        0xFFF5F7FC, 5);
            } else if (raw.equals("EXPAND") || raw.equals("COLLAPSE")) {
                fillRoundedRect(graphics, x + 2, y + 2, x + width - 2, y + height - 2,
                        hovered ? 0x553F83D8 : 0x2A2F3B50, 9);
                String arrow = raw.equals("COLLAPSE") ? "⌄" : "›";
                int arrowWidth = this.font.width(arrow);
                graphics.drawString(this.font, arrow,
                        x + (width - arrowWidth) / 2, y + (height - 8) / 2,
                        hovered ? theme.accent() : theme.muted());
            } else if (raw.startsWith("INFO ")) {
                String info = raw.substring(5);
                while (!info.isEmpty() && this.font.width(info) > width - 18) {
                    info = info.substring(0, info.length() - 1);
                }
                if (!raw.substring(5).equals(info) && !info.isEmpty()) {
                    info = info.substring(0, Math.max(0, info.length() - 1)) + "…";
                }
                graphics.drawString(this.font, info, x + 8, y + (height - 8) / 2,
                        0xFF9AA7BB);
            } else {
                graphics.drawString(this.font, "›", x + width - 14,
                        y + (height - 8) / 2, theme.muted());
            }
        }
    }

    /** Rounded rectangle helper built from scanlines; no texture dependencies. */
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

    private void renderHome(GuiGraphics g, AmethystFinderUiConfig.Theme t) {
        Minecraft client = Minecraft.getInstance();
        int x = 140;
        int y = 79;
        int line = 23;
        String[] rows = {
                "Shadow Client: " + onOff(AmethystFinderConfig.isEnabled()),
                "Block ESP: " + BlockEspConfig.enabledBlocks().size() + " block types enabled",
                "Sound Finder: " + SoundFinderConfig.getEnabledCount() + " sound events enabled",
                "Combat HUD: " + onOff(AmethystFinderPvpToolkitScreen.isHudEnabled()),
                "Auto Totem: " + onOff(AutoTotem.isEnabled()),
                "Surround: " + onOff(CombatModules.isSurroundEnabled()),
                "Block Refill: " + onOff(AutoRefill.isEnabled()),
                "Spectator alerts: " + onOff(AntiSpectatorMonitor.areAlertsEnabled()),
                "Storage ESP: " + onOff(BaseFinderModules.isStorageEspEnabled()),
                "Minimap: " + onOff(AmethystFinderUiConfig.isMinimapEnabled())
        };
        for (String row : rows) {
            g.drawString(this.font, row, x, y, t.text());
            y += line;
        }
        if (client.player != null) {
            g.drawString(this.font, "Player: "
                    + ReconModules.displayName(client.player, client.player), x, y + 5, t.accentSecondary());
            g.drawString(this.font, String.format(Locale.ROOT, "XYZ: %.1f  %.1f  %.1f",
                    client.player.getX(), client.player.getY(), client.player.getZ()), x, y + 20, t.muted());
        } else {
            g.drawString(this.font, "Join a world to show live player information.", x, y + 5, t.muted());
        }
    }
    private void renderCombat(GuiGraphics g, AmethystFinderUiConfig.Theme t) {
        Minecraft client = Minecraft.getInstance();
        int x = 140;
        int y = 80;
        if (client.player == null) {
            g.drawString(this.font, "Join a world to view combat information.", x, y, t.muted());
            return;
        }
        Player p = client.player;
        g.drawString(this.font, String.format(Locale.ROOT, "Health %.1f / %.1f   Absorption %.1f",
                p.getHealth(), p.getMaxHealth(), p.getAbsorptionAmount()), x, y, t.text());
        g.drawString(this.font, "Armour " + p.getArmorValue() + "   Hunger " + p.getFoodData().getFoodLevel()
                + "   Attack cooldown " + Math.round(p.getAttackStrengthScale(0) * 100) + "%", x, y + 18, t.text());
        g.drawString(this.font, "Auto Totem threshold: " + AutoTotem.getThreshold() + " HP", x, y + 42, t.muted());
        g.drawString(this.font, "Spectator alerts only see spectators already tracked by your client.",
                x, y + 62, t.muted());
        g.drawString(this.font, "Surround and Block Refill are optional defensive/building utilities.",
                x, y + 80, t.muted());
        g.drawString(this.font, "Auto Sprint: " + onOff(CombatAssistModules.isAutoSprintEnabled()),
                x, y + 101, t.text());
        g.drawString(this.font, "Player Radar: " + onOff(CombatAssistModules.isPlayerRadarEnabled())
                        + "   Range: " + CombatAssistModules.getRadarRange() + " blocks",
                x, y + 120, t.text());
    }

    private void renderMovement(GuiGraphics g, AmethystFinderUiConfig.Theme t) {
        int x = 140;
        int y = 82;
        g.drawString(this.font, "MOVEMENT AUTOMATION", x, y, t.accent());
        g.drawString(this.font, "Auto Sprint: " + onOff(CombatAssistModules.isAutoSprintEnabled()),
                x, y + 24, t.text());
        g.drawString(this.font, "Auto Firework: " + onOff(UtilityAutomationModules.isAutoFireworkEnabled()),
                x, y + 44, t.text());
        g.drawString(this.font, "Pearl: " + AmethystFinderKeybinds.pearlName()
                        + "   Elytra: " + AmethystFinderKeybinds.elytraName(),
                x, y + 64, t.text());
        g.drawString(this.font, "Pearl uses an inventory pearl; Elytra swaps the chest slot.",
                x, y + 88, t.muted());
    }

    private void renderUtility(GuiGraphics g, AmethystFinderUiConfig.Theme t) {
        int x = 140;
        int y = 82;
        g.drawString(this.font, "UTILITY AUTOMATION", x, y, t.accent());
        g.drawString(this.font, "Auto Mine: " + onOff(UtilityAutomationModules.isAutoMineEnabled())
                        + "   Auto Tool: " + onOff(UtilityAutomationModules.isAutoToolEnabled()),
                x, y + 24, t.text());
        g.drawString(this.font, "Auto Eat: " + onOff(UtilityAutomationModules.isAutoEatEnabled())
                        + "   Hunger threshold: " + UtilityAutomationModules.getEatAtHunger(),
                x, y + 44, t.text());
        g.drawString(this.font, "Auto TPA: " + onOff(ServerAutomationModules.isAutoTpaEnabled()),
                x, y + 64, t.text());
        g.drawString(this.font, "Auto Mine breaks the block under your crosshair while enabled.",
                x, y + 88, t.muted());
        g.drawString(this.font, "Auto Tool chooses the fastest suitable hotbar tool for that block.",
                x, y + 108, t.muted());
        g.drawString(this.font, "Auto TPA sends the standard /tpa <player> command when you aim at a player.",
                x, y + 128, t.muted());
    }

    private void renderBases(GuiGraphics g, AmethystFinderUiConfig.Theme t) {
        Minecraft client = Minecraft.getInstance();
        int x = 140;
        int y = 82;

        g.drawString(this.font, "STORAGE HUNT", x, y, t.accent());
        g.drawString(this.font, "Storage ESP: " + onOff(BaseFinderModules.isStorageEspEnabled())
                        + "   Found: " + BaseFinderModules.getStorageCount(),
                x, y + 22, t.text());
        g.drawString(this.font, "Base clues ESP: " + onOff(BaseFinderModules.isBaseCluesEnabled())
                        + "   Found: " + BaseFinderModules.getBaseClueCount(),
                x, y + 42, t.text());
        g.drawString(this.font, "Advanced clues: " + onOff(BaseFinderModules.isAdvancedCluesEnabled())
                        + "   Found: " + BaseFinderModules.getAdvancedBaseClueCount(),
                x, y + 62, t.text());
        g.drawString(this.font, "Storage HUD: " + onOff(BaseFinderModules.isHudEnabled()),
                x, y + 82, t.text());

        if (client.player != null && client.level != null) {
            var nearest = BaseFinderModules.getNearestStorage();
            if (nearest != null) {
                int distance = Math.round((float) Math.sqrt(client.player.blockPosition().distSqr(nearest)));
                g.drawString(this.font, "Nearest storage: " + nearest.getX() + ", "
                                + nearest.getY() + ", " + nearest.getZ()
                                + "  (" + distance + " blocks)",
                        x, y + 88, t.accentSecondary());
            } else {
                g.drawString(this.font, "Nearest storage: no matching blocks in scanned chunks yet.",
                        x, y + 88, t.muted());
            }
        } else {
            g.drawString(this.font, "Join a world to scan nearby storage.", x, y + 88, t.muted());
        }

        g.drawString(this.font, "Storage: chests, trapped/ender chests, barrels, hoppers, shulker boxes.",
                x, y + 116, t.muted());
        g.drawString(this.font, "Base clues: beds, crafting tables, furnaces, workstations and anvils.",
                x, y + 136, t.muted());
        g.drawString(this.font, "Only chunks already loaded by your client are scanned. A clue is not proof of a base.",
                x, y + 156, t.muted());
        g.drawString(this.font, "Sus Chunk: " + onOff(SusChunkFinderConfig.isEnabled())
                        + "   Candidate chunks: " + SusChunkScanner.getSuspiciousChunks().size()
                        + "   Threshold: " + SusChunkFinderConfig.getMinimumCount(),
                x, y + 179, t.accentSecondary());
        g.drawString(this.font, "Scores storage, workstations, redstone, lighting and tunnel shapes in loaded chunks only.",
                x, y + 198, t.muted());
    }

    private void renderRecon(GuiGraphics g, AmethystFinderUiConfig.Theme t) {
        int x = 140;
        int y = 82;
        g.drawString(this.font, "RECON / COORDINATE TOOLS", x, y, t.accent());
        g.drawString(this.font, "Player ESP: " + onOff(ReconModules.isPlayerEspEnabled())
                        + "   Tracers: " + onOff(ReconModules.isTracersEnabled()),
                x, y + 24, t.text());
        g.drawString(this.font, "Name Protect: " + onOff(ReconModules.isNameProtectEnabled())
                        + " (local Shadow Client overlays only)",
                x, y + 44, t.text());
        g.drawString(this.font, "Freecam: " + onOff(FreecamModules.isEnabled())
                        + "   Key: " + AmethystFinderKeybinds.freecamName(),
                x, y + 64, t.text());
        var waypoint = ReconModules.getWaypoint();
        if (waypoint == null) {
            g.drawString(this.font, "Waypoint: none saved. Use Save current coordinates.",
                    x, y + 74, t.muted());
        } else {
            int distance = ReconModules.getWaypointDistance(Minecraft.getInstance());
            g.drawString(this.font, "Waypoint: " + waypoint.getX() + ", "
                            + waypoint.getY() + ", " + waypoint.getZ()
                            + "   Distance: " + (distance < 0 ? "—" : distance + " blocks"),
                    x, y + 74, t.accentSecondary());
        }
        g.drawString(this.font, "ESP and tracers show player entities currently tracked by your client.",
                x, y + 101, t.muted());
    }

    private void renderWorld(GuiGraphics g, AmethystFinderUiConfig.Theme t) {
        Minecraft client = Minecraft.getInstance();
        int x = 140;
        int y = 82;
        if (client.player == null || client.level == null) {
            g.drawString(this.font, "Join a world to view coordinates and scanner status.", x, y, t.muted());
            return;
        }
        var p = client.player;
        var pos = p.blockPosition();
        g.drawString(this.font, "Dimension: " + client.level.dimension().identifier(), x, y, t.text());
        g.drawString(this.font, "Position: " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ(), x, y + 20, t.text());
        g.drawString(this.font, "Chunk: " + (pos.getX() >> 4) + ", " + (pos.getZ() >> 4), x, y + 40, t.text());
        g.drawString(this.font, "Amethyst markers found: " + AmethystChunkScanner.getFoundClusters().size(),
                x, y + 60, t.accentSecondary());
        g.drawString(this.font, "Block highlights cached: " + BlockEspScanner.getHighlights().size(),
                x, y + 80, t.accentSecondary());
        g.drawString(this.font, "Sizes: full " + onOff(AmethystFinderConfig.isFullyGrownEnabled())
                        + " / large " + onOff(AmethystFinderConfig.isLargeBudEnabled())
                        + " / medium " + onOff(AmethystFinderConfig.isMediumBudEnabled())
                        + " / small " + onOff(AmethystFinderConfig.isSmallBudEnabled()),
                x, y + 100, t.text());
        g.drawString(this.font, "Only already-loaded client chunks are scanned.", x, y + 122, t.muted());
    }

    private void renderBlocks(GuiGraphics g, AmethystFinderUiConfig.Theme t) {
        int pages = Math.max(1, (ALL_BLOCKS.size() + BLOCK_PAGE_SIZE - 1) / BLOCK_PAGE_SIZE);
        int page = Math.min(blockPage, pages - 1);
        int start = page * BLOCK_PAGE_SIZE;
        int end = Math.min(start + BLOCK_PAGE_SIZE, ALL_BLOCKS.size());
        int x = 24;
        int contentWidth = Math.max(1, this.width - 48);
        int toggleWidth = Math.min(58, Math.max(42, contentWidth / 5));
        int colourWidth = Math.min(82, Math.max(58, contentWidth / 4));
        int labelX = x + toggleWidth + 8;
        int labelRight = x + contentWidth - colourWidth - 8;
        int maxLabelWidth = Math.max(16, labelRight - labelX);

        g.drawString(this.font, "PAGE " + (page + 1) + " / " + pages
                + "   ENABLED " + BlockEspConfig.enabledBlocks().size(), x, 148, t.accentSecondary());

        for (int i = start; i < end; i++) {
            BlockEntry entry = ALL_BLOCKS.get(i);
            String id = entry.id();
            String shown = id;
            while (!shown.isEmpty()
                    && this.font.width(shown + (shown.equals(id) ? "" : "…")) > maxLabelWidth) {
                shown = shown.substring(0, shown.length() - 1);
            }
            if (!shown.equals(id)) shown += "…";
            boolean enabled = BlockEspConfig.isEnabled(entry.id());
            int rowTop = 160 + (i - start) * 26;
            g.drawString(this.font, shown, labelX, rowTop + 6,
                    enabled ? BlockEspConfig.getColor(entry.id()) : t.muted());
        }
    }

    private void renderSounds(GuiGraphics g, AmethystFinderUiConfig.Theme t) {
        int pages = Math.max(1, (SoundFinderConfig.getSoundIds().size() + SOUND_PAGE_SIZE - 1)
                / SOUND_PAGE_SIZE);
        int page = Math.min(soundPage, pages - 1);
        int start = page * SOUND_PAGE_SIZE;
        int end = Math.min(start + SOUND_PAGE_SIZE, SoundFinderConfig.getSoundIds().size());
        int x = 24;
        g.drawString(this.font, "ENABLED EVENTS " + SoundFinderConfig.getEnabledCount()
                + "   PAGE " + (page + 1) + " / " + pages, x, 148, t.accentSecondary());

        for (int i = start; i < end; i++) {
            String id = SoundFinderConfig.getSoundIds().get(i);
            String shown = id;
            int maxWidth = Math.max(20, this.width - x - 78);
            while (!shown.isEmpty()
                    && this.font.width(shown + (shown.equals(id) ? "" : "…")) > maxWidth) {
                shown = shown.substring(0, shown.length() - 1);
            }
            if (!shown.equals(id)) shown += "…";
            int rowTop = 160 + (i - start) * 26;
            g.drawString(this.font, shown, x + 62, rowTop + 6,
                    SoundFinderConfig.isEnabled(id) ? t.text() : t.muted());
        }
    }

    private void renderVisuals(GuiGraphics g, AmethystFinderUiConfig.Theme t) {
        int x = 140;
        int y = 84;
        g.drawString(this.font, "Current theme: " + t.name(), x, y, t.accent());
        g.drawString(this.font, "Minimap: " + onOff(AmethystFinderUiConfig.isMinimapEnabled()), x, y + 24, t.text());
        g.drawString(this.font, "Player dots: " + onOff(AmethystFinderUiConfig.isMinimapShowEntities()),
                x, y + 44, t.text());
        g.drawString(this.font, "ClickGUI theme and map options are saved automatically.",
                x, y + 68, t.muted());
    }

    private void renderGear(GuiGraphics g, AmethystFinderUiConfig.Theme t) {
        Minecraft client = Minecraft.getInstance();
        int x = 32;
        int y = 142;
        Player player = client.player;
        if (player == null) {
            g.drawString(this.font, "Join a world to inspect equipped gear.", x, y, t.muted());
            return;
        }
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET};
        String[] names = {"Helmet", "Chestplate", "Leggings", "Boots"};
        for (int i = 0; i < slots.length; i++) {
            var stack = player.getItemBySlot(slots[i]);
            String value = stack.isEmpty() ? "Empty" : stack.getHoverName().getString();
            if (!stack.isEmpty() && stack.getMaxDamage() > 0) {
                value += "  durability " + (stack.getMaxDamage() - stack.getDamageValue())
                        + "/" + stack.getMaxDamage();
            }
            g.drawString(this.font, names[i] + ": " + value, x, y + i * 24, t.text());
        }
        g.drawString(this.font, "Main hand: " + player.getMainHandItem().getHoverName().getString(),
                x, y + 112, t.accentSecondary());
        g.drawString(this.font, "Off hand: " + player.getOffhandItem().getHoverName().getString(),
                x, y + 136, t.accentSecondary());
    }

    private void renderSettings(GuiGraphics g, AmethystFinderUiConfig.Theme t) {
        int x = 140;
        int y = 82;
        g.drawString(this.font, "THEME & CLIENT SETTINGS", x, y, t.accent());
        g.drawString(this.font, "Theme: " + t.name(), x, y + 26, t.text());
        g.drawString(this.font, "Open menu: " + AmethystFinderKeybinds.openMenuName()
                        + "   Minimap: " + AmethystFinderKeybinds.minimapName()
                        + "   Combat HUD: " + AmethystFinderKeybinds.combatHudName(),
                x, y + 50, t.text());
        g.drawString(this.font, "Module hotkeys: Options > Controls > Shadow Client.",
                x, y + 78, t.accentSecondary());
        g.drawString(this.font, "Changes are saved to your local Minecraft config folder.",
                x, y + 98, t.muted());
        g.drawString(this.font, "Scanners use client-loaded chunks and client-received sounds only.",
                x, y + 118, t.muted());
    }

    private static String onOff(boolean value) { return value ? "ON" : "OFF"; }

    private record BlockEntry(Block block, String id) {}

}
