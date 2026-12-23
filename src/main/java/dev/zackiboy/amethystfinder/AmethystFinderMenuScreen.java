package dev.zackiboy.amethystfinder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;

/**
 * Single-window ClickGUI. Every setting is controlled from category tabs inside
 * this screen; module controls never navigate to another module screen.
 */
public final class AmethystFinderMenuScreen extends Screen {
    private static final String[] CATEGORIES = {
            "Home", "Combat", "PvP+", "Bases", "Movement", "Utility", "Recon", "World", "Blocks", "Sounds", "Visuals", "Gear", "Settings"
    };
    private static final int BLOCK_PAGE_SIZE = 7;
    private static final int SOUND_PAGE_SIZE = 7;
    private static final int[] BLOCK_COLOURS = {
            0xFFFF55CC, 0xFF55DDFF, 0xFF66E08A, 0xFFFFB454, 0xFFAA88FF, 0xFFFFFFFF
    };
    private static final List<BlockEntry> ALL_BLOCKS = loadBlocks();

    private final Screen parent;
    private final String category;
    private final int blockPage;
    private final int soundPage;

    public AmethystFinderMenuScreen() {
        this(null, "Home", 0, 0);
    }

    public AmethystFinderMenuScreen(Screen parent) {
        this(parent, "Home", 0, 0);
    }

    private AmethystFinderMenuScreen(Screen parent, String category, int blockPage, int soundPage) {
        super(Component.literal("AmethystFinder ClickGUI"));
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

    @Override
    protected void init() {
        int sidebarX = 16;
        int sidebarY = 62;
        int sidebarWidth = 102;
        int sidebarStep = 22;

        for (int i = 0; i < CATEGORIES.length; i++) {
            String item = CATEGORIES[i];
            int y = sidebarY + i * sidebarStep;
            addRenderableWidget(Button.builder(Component.literal(
                            (item.equals(category) ? "» " : "") + item),
                    button -> switchTo(item))
                    .bounds(sidebarX, y, sidebarWidth, 23).build());
        }

        int contentX = 132;
        int contentWidth = Math.max(180, this.width - contentX - 18);
        int rowY = 92;
        int rowStep = 31;
        int halfWidth = Math.max(80, (contentWidth - 14) / 2);

        switch (category) {
            case "Home" -> initHome(contentX, rowY, halfWidth, rowStep);
            case "Combat" -> initCombat(contentX, rowY, halfWidth, rowStep);
            case "PvP+" -> initAdvancedCombat(contentX, rowY, halfWidth, rowStep);
            case "Bases" -> initBases(contentX, rowY, halfWidth, rowStep);
            case "Movement" -> initMovement(contentX, rowY, halfWidth, rowStep);
            case "Utility" -> initUtility(contentX, rowY, halfWidth, rowStep);
            case "Recon" -> initRecon(contentX, rowY, halfWidth, rowStep);
            case "World" -> initWorld(contentX, rowY, halfWidth, rowStep);
            case "Blocks" -> initBlocks(contentX, rowY, contentWidth);
            case "Sounds" -> initSounds(contentX, rowY, contentWidth);
            case "Visuals" -> initVisuals(contentX, rowY, halfWidth, rowStep);
            case "Gear" -> { }
            case "Settings" -> initSettings(contentX, rowY, halfWidth, rowStep);
            default -> initHome(contentX, rowY, halfWidth, rowStep);
        }

        addRenderableWidget(Button.builder(Component.literal("Close  [ESC]"),
                button -> Minecraft.getInstance().setScreen(parent))
                .bounds(this.width - 116, this.height - 30, 100, 20).build());
    }

    private void initHome(int x, int y, int w, int step) {
        addToggle("Amethyst Finder", AmethystFinderConfig.isEnabled(), x, y, w,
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
        addToggle("Combat HUD", AmethystFinderPvpToolkitScreen.isHudEnabled(), x, y, w,
                AmethystFinderPvpToolkitScreen::toggleHud);
        addToggle("Auto Totem", AutoTotem.isEnabled(), x + w + 12, y, w,
                () -> AutoTotem.setEnabled(!AutoTotem.isEnabled()));
        addAction("Totem threshold: " + AutoTotem.getThreshold() + " HP", x, y + step, w,
                AutoTotem::cycleThreshold);
        addToggle("Surround", CombatModules.isSurroundEnabled(), x + w + 12, y + step, w,
                () -> CombatModules.setSurroundEnabled(!CombatModules.isSurroundEnabled()));
        addToggle("Block Refill", AutoRefill.isEnabled(), x, y + step * 2, w,
                () -> AutoRefill.setEnabled(!AutoRefill.isEnabled()));
        addToggle("Spectator Alerts", AntiSpectatorMonitor.areAlertsEnabled(), x + w + 12, y + step * 2, w,
                AntiSpectatorMonitor::toggleAlerts);
        addAction("Spectator radius: " + AntiSpectatorMonitor.getRadius() + " blocks",
                x, y + step * 3, w, AntiSpectatorMonitor::cycleRadius);
        addToggle("Auto Sprint", CombatAssistModules.isAutoSprintEnabled(),
                x + w + 12, y + step * 3, w,
                () -> CombatAssistModules.setAutoSprintEnabled(!CombatAssistModules.isAutoSprintEnabled()));
        addToggle("Triggerbot (crosshair)", CombatAssistModules.isTriggerbotEnabled(),
                x, y + step * 4, w,
                () -> CombatAssistModules.setTriggerbotEnabled(!CombatAssistModules.isTriggerbotEnabled()));
        addToggle("Player Radar", CombatAssistModules.isPlayerRadarEnabled(),
                x + w + 12, y + step * 4, w,
                () -> CombatAssistModules.setPlayerRadarEnabled(!CombatAssistModules.isPlayerRadarEnabled()));
        addAction("Radar range: " + CombatAssistModules.getRadarRange() + " blocks",
                x, y + step * 5, w, CombatAssistModules::cycleRadarRange);
    }

    private void initBases(int x, int y, int w, int step) {
        addToggle("Storage ESP", BaseFinderModules.isStorageEspEnabled(), x, y, w,
                BaseFinderModules::toggleStorageEsp);
        addToggle("Base clues ESP", BaseFinderModules.isBaseCluesEnabled(),
                x + w + 12, y, w, BaseFinderModules::toggleBaseClues);
        addToggle("Storage HUD", BaseFinderModules.isHudEnabled(),
                x, y + step, w, BaseFinderModules::toggleHud);
        addAction("Rescan loaded chunks", x + w + 12, y + step, w,
                BlockEspScanner::rescanLoadedChunks);
        addAction("Enable container sound hunt", x, y + step * 2, w,
                () -> SoundFinderConfig.applyPreset(SoundFinderConfig.Preset.CONTAINERS));
        addAction("Clear sound markers", x + w + 12, y + step * 2, w,
                SoundFinderTracker::clear);
    }

    private void initAdvancedCombat(int x, int y, int w, int step) {
        addToggle("Kill Aura", AdvancedPvPModules.isKillAuraEnabled(), x, y, w,
                AdvancedPvPModules::toggleKillAura);
        addToggle("Aim Assist", AdvancedPvPModules.isAimAssistEnabled(),
                x + w + 12, y, w, AdvancedPvPModules::toggleAimAssist);
        addToggle("Velocity", AdvancedPvPModules.isVelocityEnabled(),
                x, y + step, w, AdvancedPvPModules::toggleVelocity);
        addToggle("Reach", AdvancedPvPModules.isReachEnabled(),
                x + w + 12, y + step, w, AdvancedPvPModules::toggleReach);
        addAction("Attack range: " + AdvancedPvPModules.getAttackRange() + " blocks",
                x, y + step * 2, w, AdvancedPvPModules::cycleAttackRange);
        addToggle("Auto Crystal", AdvancedPvPModules.isAutoCrystalEnabled(),
                x + w + 12, y + step * 2, w, AdvancedPvPModules::toggleAutoCrystal);
        addToggle("Auto Hit Crystal (place obsidian)",
                AdvancedPvPModules.isAutoHitCrystalEnabled(),
                x, y + step * 3, w, AdvancedPvPModules::toggleAutoHitCrystal);
        addToggle("Anchor Macro",
                AdvancedPvPModules.isAnchorMacroEnabled(),
                x + w + 12, y + step * 3, w, AdvancedPvPModules::toggleAnchorMacro);
    }

    private void initMovement(int x, int y, int w, int step) {
        addToggle("Auto Sprint", CombatAssistModules.isAutoSprintEnabled(), x, y, w,
                () -> CombatAssistModules.setAutoSprintEnabled(!CombatAssistModules.isAutoSprintEnabled()));
        addToggle("Auto Firework", UtilityAutomationModules.isAutoFireworkEnabled(),
                x + w + 12, y, w, UtilityAutomationModules::toggleAutoFirework);
        // Pearl hotkey is rebound in Options > Controls > AmethystFinder.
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
    }

    private void initWorld(int x, int y, int w, int step) {
        addToggle("Amethyst scanning", AmethystFinderConfig.isEnabled(), x, y, w,
                () -> AmethystFinderConfig.setEnabled(!AmethystFinderConfig.isEnabled()));
        addToggle("Surface circles", AmethystFinderConfig.areMarkersVisible(), x + w + 12, y, w,
                () -> AmethystFinderConfig.setMarkersVisible(!AmethystFinderConfig.areMarkersVisible()));
        addAction("Refresh loaded-chunk scan", x, y + step, w,
                AmethystChunkScanner::rescanLoadedChunks);
        addAction("Clear sound markers", x + w + 12, y + step, w,
                SoundFinderTracker::clear);
    }

    private void initBlocks(int x, int y, int contentWidth) {
        int pages = Math.max(1, (ALL_BLOCKS.size() + BLOCK_PAGE_SIZE - 1) / BLOCK_PAGE_SIZE);
        int page = Math.min(blockPage, pages - 1);
        int start = page * BLOCK_PAGE_SIZE;
        int end = Math.min(start + BLOCK_PAGE_SIZE, ALL_BLOCKS.size());
        int toggleWidth = 58;
        int colourWidth = 82;
        int labelX = x + toggleWidth + 8;
        int colourX = x + contentWidth - colourWidth;

        for (int i = start; i < end; i++) {
            BlockEntry entry = ALL_BLOCKS.get(i);
            int row = i - start;
            int rowY = y + row * 26;
            addRenderableWidget(Button.builder(Component.literal(
                            BlockEspConfig.isEnabled(entry.id()) ? "ON" : "OFF"),
                    button -> {
                        BlockEspConfig.setEnabled(entry.id(), !BlockEspConfig.isEnabled(entry.id()));
                        BlockEspScanner.rescanLoadedChunks();
                        refresh();
                    }).bounds(x, rowY, toggleWidth, 20).build());

            addRenderableWidget(Button.builder(Component.literal("Colour"),
                    button -> {
                        int next = nextColour(BlockEspConfig.getColor(entry.id()));
                        BlockEspConfig.setColor(entry.id(), next);
                        refresh();
                    }).bounds(colourX, rowY, colourWidth, 20).build());
        }

        addRenderableWidget(Button.builder(Component.literal("Previous"),
                button -> navigatePages(category, Math.max(0, page - 1), soundPage))
                .bounds(x, this.height - 62, 80, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Next"),
                button -> navigatePages(category, Math.min(pages - 1, page + 1), soundPage))
                .bounds(x + 86, this.height - 62, 70, 20).build());
    }

    private void initSounds(int x, int y, int contentWidth) {
        int pages = Math.max(1, (SoundFinderConfig.getSoundIds().size() + SOUND_PAGE_SIZE - 1)
                / SOUND_PAGE_SIZE);
        int page = Math.min(soundPage, pages - 1);
        int start = page * SOUND_PAGE_SIZE;
        int end = Math.min(start + SOUND_PAGE_SIZE, SoundFinderConfig.getSoundIds().size());

        int presetWidth = Math.max(54, (contentWidth - 16) / 5);
        addRenderableWidget(Button.builder(Component.literal("Notes"),
                button -> { SoundFinderConfig.applyPreset(SoundFinderConfig.Preset.NOTE_BLOCKS); refresh(); })
                .bounds(x, 62, presetWidth, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Containers"),
                button -> { SoundFinderConfig.applyPreset(SoundFinderConfig.Preset.CONTAINERS); refresh(); })
                .bounds(x + presetWidth + 4, 62, presetWidth, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Interactables"),
                button -> { SoundFinderConfig.applyPreset(SoundFinderConfig.Preset.INTERACTABLES); refresh(); })
                .bounds(x + (presetWidth + 4) * 2, 62, presetWidth, 20).build());
        addRenderableWidget(Button.builder(Component.literal("All"),
                button -> { SoundFinderConfig.setAll(true); refresh(); })
                .bounds(x + (presetWidth + 4) * 3, 62, presetWidth, 20).build());
        addRenderableWidget(Button.builder(Component.literal("None"),
                button -> { SoundFinderConfig.setAll(false); refresh(); })
                .bounds(x + (presetWidth + 4) * 4, 62, presetWidth, 20).build());

        for (int i = start; i < end; i++) {
            String id = SoundFinderConfig.getSoundIds().get(i);
            int rowY = y + (i - start) * 26;
            addRenderableWidget(Button.builder(Component.literal(
                            SoundFinderConfig.isEnabled(id) ? "ON" : "OFF"),
                    button -> {
                        SoundFinderConfig.setEnabled(id, !SoundFinderConfig.isEnabled(id));
                        refresh();
                    }).bounds(x, rowY, 54, 20).build());
        }

        addRenderableWidget(Button.builder(Component.literal("Previous"),
                button -> navigatePages(category, blockPage, Math.max(0, page - 1)))
                .bounds(x, this.height - 62, 80, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Next"),
                button -> navigatePages(category, blockPage, Math.min(pages - 1, page + 1)))
                .bounds(x + 86, this.height - 62, 70, 20).build());
    }

    private void initVisuals(int x, int y, int w, int step) {
        addAction("Theme: " + AmethystFinderUiConfig.theme().name(), x, y, w,
                () -> AmethystFinderUiConfig.cycleTheme());
        addToggle("Minimap", AmethystFinderUiConfig.isMinimapEnabled(), x + w + 12, y, w,
                AmethystFinderUiConfig::toggleMinimap);
        addToggle("Player dots", AmethystFinderUiConfig.isMinimapShowEntities(), x, y + step, w,
                AmethystFinderUiConfig::toggleMinimapShowEntities);
        addAction("Block ESP colour preset", x + w + 12, y + step, w, this::cycleEnabledBlockColours);
        addAction("Refresh Block ESP scan", x, y + step * 2, w,
                BlockEspScanner::rescanLoadedChunks);
    }

    private void initSettings(int x, int y, int w, int step) {
        addAction("Colour theme: " + AmethystFinderUiConfig.theme().name(), x, y, w,
                AmethystFinderUiConfig::cycleTheme);
        addToggle("Minimap", AmethystFinderUiConfig.isMinimapEnabled(), x + w + 12, y, w,
                AmethystFinderUiConfig::toggleMinimap);
        addToggle("Minimap player dots", AmethystFinderUiConfig.isMinimapShowEntities(),
                x, y + step, w, AmethystFinderUiConfig::toggleMinimapShowEntities);
    }

    private void addToggle(String label, boolean enabled, int x, int y, int width, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label + ": " + (enabled ? "ON" : "OFF")),
                button -> { action.run(); refresh(); })
                .bounds(x, y, width, 22).build());
    }

    private void addAction(String label, int x, int y, int width, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label),
                button -> { action.run(); refresh(); })
                .bounds(x, y, width, 22).build());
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
        graphics.fill(0, 0, this.width, this.height, 0xB9000000);
        int panelRight = this.width - 16;
        int panelBottom = this.height - 16;
        graphics.fill(12, 12, panelRight, panelBottom, theme.background());
        graphics.fill(12, 12, panelRight, 15, theme.accent());
        graphics.fill(12, 16, 122, panelBottom, theme.panel());
        graphics.fill(124, 16, panelRight, panelBottom, theme.panel());
        graphics.fill(122, 16, 124, panelBottom, theme.accentSecondary());

        graphics.drawString(this.font, "AMETHYST", 24, 25, theme.accent());
        graphics.drawString(this.font, "FINDER  /  CLICKGUI", 24, 38, theme.text());
        graphics.drawString(this.font, "MODULES", 24, 51, theme.muted());

        graphics.drawString(this.font, category.toUpperCase(Locale.ROOT), 138, 28, theme.accent());
        graphics.drawString(this.font, "All modules and settings stay in this window", 138, 43, theme.muted());

        switch (category) {
            case "Home" -> renderHome(graphics, theme);
            case "Combat" -> renderCombat(graphics, theme);
            case "PvP+" -> renderAdvancedCombat(graphics, theme);
            case "Bases" -> renderBases(graphics, theme);
            case "Movement" -> renderMovement(graphics, theme);
            case "Utility" -> renderUtility(graphics, theme);
            case "Recon" -> renderRecon(graphics, theme);
            case "World" -> renderWorld(graphics, theme);
            case "Blocks" -> renderBlocks(graphics, theme);
            case "Sounds" -> renderSounds(graphics, theme);
            case "Visuals" -> renderVisuals(graphics, theme);
            case "Gear" -> renderGear(graphics, theme);
            case "Settings" -> renderSettings(graphics, theme);
            default -> renderHome(graphics, theme);
        }

        graphics.drawString(this.font, "O menu   •   ESC close   •   Theme " + theme.name(),
                138, this.height - 30, theme.muted());
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderHome(GuiGraphics g, AmethystFinderUiConfig.Theme t) {
        Minecraft client = Minecraft.getInstance();
        int x = 140;
        int y = 79;
        int line = 23;
        String[] rows = {
                "Amethyst Finder: " + onOff(AmethystFinderConfig.isEnabled()),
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
        g.drawString(this.font, "Auto Sprint: " + onOff(CombatAssistModules.isAutoSprintEnabled())
                        + "   Triggerbot: " + onOff(CombatAssistModules.isTriggerbotEnabled()),
                x, y + 101, t.text());
        g.drawString(this.font, "Player Radar: " + onOff(CombatAssistModules.isPlayerRadarEnabled())
                        + "   Range: " + CombatAssistModules.getRadarRange() + " blocks",
                x, y + 120, t.text());
        g.drawString(this.font, "Triggerbot only attacks a player already under your crosshair.",
                x, y + 140, t.muted());
    }

    private void renderAdvancedCombat(GuiGraphics g, AmethystFinderUiConfig.Theme t) {
        int x = 140;
        int y = 82;
        g.drawString(this.font, "ADVANCED PVP", x, y, t.accent());
        g.drawString(this.font, "Kill Aura: " + onOff(AdvancedPvPModules.isKillAuraEnabled())
                        + "   Aim Assist: " + onOff(AdvancedPvPModules.isAimAssistEnabled()),
                x, y + 23, t.text());
        g.drawString(this.font, "Velocity: " + onOff(AdvancedPvPModules.isVelocityEnabled())
                        + "   Reach: " + onOff(AdvancedPvPModules.isReachEnabled()),
                x, y + 43, t.text());
        g.drawString(this.font, "Configured attack range: " + AdvancedPvPModules.getAttackRange() + " blocks",
                x, y + 63, t.text());
        g.drawString(this.font, "Auto Crystal: " + onOff(AdvancedPvPModules.isAutoCrystalEnabled())
                        + "   Auto Hit Crystal: " + onOff(AdvancedPvPModules.isAutoHitCrystalEnabled()),
                x, y + 86, t.text());
        g.drawString(this.font, "Anchor Macro: " + onOff(AdvancedPvPModules.isAnchorMacroEnabled()),
                x, y + 106, t.text());
        g.drawString(this.font, "Targets are client-tracked players with line of sight.",
                x, y + 130, t.muted());
        g.drawString(this.font, "Use only on servers where these modules are explicitly permitted.",
                x, y + 150, t.muted());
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
                        + "   Elytra: " + AmethystFinderKeybinds.elytraName()
                        + "   Mace: " + AmethystFinderKeybinds.maceName(),
                x, y + 64, t.text());
        g.drawString(this.font, "Pearl uses an inventory pearl; Elytra swaps chest slot; Mace selects a hotbar Mace.",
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
        g.drawString(this.font, "Storage HUD: " + onOff(BaseFinderModules.isHudEnabled()),
                x, y + 62, t.text());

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
    }

    private void renderRecon(GuiGraphics g, AmethystFinderUiConfig.Theme t) {
        int x = 140;
        int y = 82;
        g.drawString(this.font, "RECON / COORDINATE TOOLS", x, y, t.accent());
        g.drawString(this.font, "Player ESP: " + onOff(ReconModules.isPlayerEspEnabled())
                        + "   Tracers: " + onOff(ReconModules.isTracersEnabled()),
                x, y + 24, t.text());
        g.drawString(this.font, "Name Protect: " + onOff(ReconModules.isNameProtectEnabled())
                        + " (local AmethystFinder overlays only)",
                x, y + 44, t.text());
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
        g.drawString(this.font, "Amethyst clusters found: " + AmethystChunkScanner.getFoundClusters().size(),
                x, y + 60, t.accentSecondary());
        g.drawString(this.font, "Block highlights cached: " + BlockEspScanner.getHighlights().size(),
                x, y + 80, t.accentSecondary());
        g.drawString(this.font, "Only already-loaded client chunks are scanned.", x, y + 100, t.muted());
    }

    private void renderBlocks(GuiGraphics g, AmethystFinderUiConfig.Theme t) {
        int pages = Math.max(1, (ALL_BLOCKS.size() + BLOCK_PAGE_SIZE - 1) / BLOCK_PAGE_SIZE);
        int page = Math.min(blockPage, pages - 1);
        int start = page * BLOCK_PAGE_SIZE;
        int end = Math.min(start + BLOCK_PAGE_SIZE, ALL_BLOCKS.size());
        int x = 140;
        int y = 82;
        g.drawString(this.font, "Choose a block with its ON/OFF and Colour controls.", x, y, t.muted());
        for (int i = start; i < end; i++) {
            BlockEntry entry = ALL_BLOCKS.get(i);
            String id = entry.id().length() > 30 ? entry.id().substring(0, 27) + "..." : entry.id();
            boolean enabled = BlockEspConfig.isEnabled(entry.id());
            int colour = BlockEspConfig.getColor(entry.id());
            g.drawString(this.font, id, x + 150, y + 28 + (i - start) * 26,
                    enabled ? colour : t.muted());
        }
        g.drawString(this.font, "Page " + (page + 1) + " / " + pages
                + "   Enabled " + BlockEspConfig.enabledBlocks().size(), x, this.height - 57, t.text());
    }

    private void renderSounds(GuiGraphics g, AmethystFinderUiConfig.Theme t) {
        int pages = Math.max(1, (SoundFinderConfig.getSoundIds().size() + SOUND_PAGE_SIZE - 1)
                / SOUND_PAGE_SIZE);
        int page = Math.min(soundPage, pages - 1);
        int start = page * SOUND_PAGE_SIZE;
        int end = Math.min(start + SOUND_PAGE_SIZE, SoundFinderConfig.getSoundIds().size());
        int x = 140;
        int y = 87;
        g.drawString(this.font, "Sound events enabled: " + SoundFinderConfig.getEnabledCount(),
                x, y - 5, t.accentSecondary());
        for (int i = start; i < end; i++) {
            String id = SoundFinderConfig.getSoundIds().get(i);
            if (id.length() > 50) id = id.substring(0, 47) + "...";
            g.drawString(this.font, id, x + 62, y + (i - start) * 26,
                    SoundFinderConfig.isEnabled(SoundFinderConfig.getSoundIds().get(i)) ? t.text() : t.muted());
        }
        List<SoundFinderTracker.SoundMarker> recent = SoundFinderTracker.getRecentMarkers();
        if (!recent.isEmpty()) {
            String recentId = recent.get(0).soundId();
            g.drawString(this.font, "Last heard: " + recentId, x, this.height - 58, t.muted());
        }
        g.drawString(this.font, "Page " + (page + 1) + " / " + pages, x, this.height - 43, t.text());
    }

    private void renderVisuals(GuiGraphics g, AmethystFinderUiConfig.Theme t) {
        int x = 140;
        int y = 84;
        g.drawString(this.font, "Current theme: " + t.name(), x, y, t.accent());
        g.drawString(this.font, "Minimap: " + onOff(AmethystFinderUiConfig.isMinimapEnabled()), x, y + 25, t.text());
        g.drawString(this.font, "Map player dots: " + onOff(AmethystFinderUiConfig.isMinimapShowEntities()),
                x, y + 45, t.text());
        g.drawString(this.font, "Block ESP outline colours use the palette cycling controls.", x, y + 70, t.muted());
    }

    private void renderGear(GuiGraphics g, AmethystFinderUiConfig.Theme t) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            g.drawString(this.font, "Join a world to view held-item and armour durability.", 140, 82, t.muted());
            return;
        }
        int x = 140;
        int y = 82;
        drawGear(g, x, y, "Main hand", client.player.getMainHandItem(), t);
        drawGear(g, x, y + 25, "Off hand", client.player.getOffhandItem(), t);
        drawGear(g, x, y + 50, "Head", client.player.getItemBySlot(EquipmentSlot.HEAD), t);
        drawGear(g, x, y + 75, "Chest", client.player.getItemBySlot(EquipmentSlot.CHEST), t);
        drawGear(g, x, y + 100, "Legs", client.player.getItemBySlot(EquipmentSlot.LEGS), t);
        drawGear(g, x, y + 125, "Feet", client.player.getItemBySlot(EquipmentSlot.FEET), t);
    }

    private void drawGear(GuiGraphics g, int x, int y, String slot, net.minecraft.world.item.ItemStack stack,
                          AmethystFinderUiConfig.Theme t) {
        if (stack.isEmpty()) {
            g.drawString(this.font, slot + ": Empty", x, y, t.muted());
        } else if (!stack.isDamageableItem() || stack.getMaxDamage() <= 0) {
            g.drawString(this.font, slot + ": " + stack.getHoverName().getString() + " (no durability)",
                    x, y, t.text());
        } else {
            int max = stack.getMaxDamage();
            int remaining = Math.max(0, max - stack.getDamageValue());
            int percent = Math.round(remaining * 100.0f / max);
            g.drawString(this.font, slot + ": " + stack.getHoverName().getString()
                    + "  " + percent + "%", x, y, percent <= 15 ? 0xFFFF5555 : t.text());
        }
    }

    private void renderSettings(GuiGraphics g, AmethystFinderUiConfig.Theme t) {
        int x = 140;
        int y = 82;
        g.drawString(this.font, "Menu key: " + AmethystFinderKeybinds.openMenuName(), x, y, t.text());
        g.drawString(this.font, "Minimap key: " + AmethystFinderKeybinds.minimapName(), x, y + 22, t.text());
        g.drawString(this.font, "Combat HUD key: " + AmethystFinderKeybinds.combatHudName(), x, y + 44, t.text());
        g.drawString(this.font, "Pearl: " + AmethystFinderKeybinds.pearlName()
                + "   Elytra: " + AmethystFinderKeybinds.elytraName()
                + "   Mace: " + AmethystFinderKeybinds.maceName(), x, y + 66, t.text());
        g.drawString(this.font, "Change keys in Options > Controls > AmethystFinder.", x, y + 88, t.muted());
        g.drawString(this.font, "This is one window: categories swap panels, not screens.", x, y + 91, t.accentSecondary());
    }

    private static String onOff(boolean value) {
        return value ? "ON" : "OFF";
    }

    private record BlockEntry(Block block, String id) {}
}
