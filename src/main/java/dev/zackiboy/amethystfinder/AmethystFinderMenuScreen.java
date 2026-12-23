package dev.zackiboy.amethystfinder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.HashMap;
import java.util.Map;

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
            "Home", "Combat", "Bases", "Movement", "Utility", "Recon", "World", "Blocks", "Sounds", "Visuals", "Gear", "Settings"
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
        super(Component.literal("Shadow Client"));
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
        int sidebarX = 18;
        int sidebarY = 62;
        int sidebarWidth = 98;
        int sidebarStep = 24;

        for (int i = 0; i < CATEGORIES.length; i++) {
            String item = CATEGORIES[i];
            int y = sidebarY + i * sidebarStep;
            addRenderableWidget(Button.builder(Component.literal(
                            (item.equals(category) ? "» " : "") + item),
                    button -> switchTo(item))
                    .bounds(sidebarX, y, sidebarWidth, 22).build());
        }

        int contentX = 150;
        int contentWidth = Math.max(180, this.width - contentX - 40);
        int rowY = 94;
        int rowStep = 32;
        int halfWidth = Math.max(80, (contentWidth - 12) / 2);

        switch (category) {
            case "Home" -> initHome(contentX, rowY, halfWidth, rowStep);
            case "Combat" -> initCombat(contentX, rowY, halfWidth, rowStep);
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
                .bounds(this.width - 118, this.height - 31, 102, 22).build());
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

        addToggle("Sus Chunk", SusChunkFinderConfig.isEnabled(), x, y + step * 3, w,
                () -> SusChunkFinderConfig.setEnabled(!SusChunkFinderConfig.isEnabled()));
        addAction("Min containers: " + SusChunkFinderConfig.getMinimumCount(),
                x + w + 12, y + step * 3, w, SusChunkFinderConfig::cycleMinimumCount);
        addToggle("Chests", SusChunkFinderConfig.isChestsEnabled(), x, y + step * 4, w,
                SusChunkFinderConfig::toggleChests);
        addToggle("Barrels", SusChunkFinderConfig.isBarrelsEnabled(), x + w + 12, y + step * 4, w,
                SusChunkFinderConfig::toggleBarrels);
        addToggle("Hoppers", SusChunkFinderConfig.isHoppersEnabled(), x, y + step * 5, w,
                SusChunkFinderConfig::toggleHoppers);
        addToggle("Shulkers", SusChunkFinderConfig.isShulkersEnabled(), x + w + 12, y + step * 5, w,
                SusChunkFinderConfig::toggleShulkers);
        addToggle("Ender chests", SusChunkFinderConfig.isEnderChestsEnabled(), x, y + step * 6, w,
                SusChunkFinderConfig::toggleEnderChests);
        addAction("Sus marker colour", x + w + 12, y + step * 6, w,
                SusChunkFinderConfig::cycleMarkerColour);
    }

    private void initMovement(int x, int y, int w, int step) {
        addToggle("Auto Sprint", CombatAssistModules.isAutoSprintEnabled(), x, y, w,
                () -> CombatAssistModules.setAutoSprintEnabled(!CombatAssistModules.isAutoSprintEnabled()));
        addToggle("Auto Firework", UtilityAutomationModules.isAutoFireworkEnabled(),
                x + w + 12, y, w, UtilityAutomationModules::toggleAutoFirework);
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
        int toggleWidth = 58;
        int colourWidth = 82;
        int labelX = x + toggleWidth + 8;
        int colourX = x + contentWidth - colourWidth;        for (int i = start; i < end; i++) {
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

        int settingsY = y + SOUND_PAGE_SIZE * 26 + 4;
        addAction("Marker colour", x, settingsY, Math.max(90, (contentWidth - 16) / 3),
                SoundFinderConfig::cycleMarkerColour);
        addAction("Lifetime: " + SoundFinderConfig.getMarkerLifetimeSeconds() + "s",
                x + Math.max(90, (contentWidth - 16) / 3) + 8, settingsY,
                Math.max(90, (contentWidth - 16) / 3), SoundFinderConfig::cycleMarkerLifetime);
        addAction("Range: " + SoundFinderConfig.getMaxRenderDistance() + " blocks",
                x + (Math.max(90, (contentWidth - 16) / 3) + 8) * 2, settingsY,
                Math.max(90, (contentWidth - 16) / 3), SoundFinderConfig::cycleMaxRenderDistance);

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

        graphics.fill(0, 0, this.width, this.height, 0xA9000000);
        int left = 12;
        int top = 12;
        int right = this.width - 12;
        int bottom = this.height - 12;
        int sidebarRight = 126;

        fillRoundedRect(graphics, left - 2, top - 1, right + 2, bottom + 2,
                0xD5000000, 14);
        fillRoundedRect(graphics, left, top, right, bottom, 0xFF41495A, 13);
        fillRoundedRect(graphics, left + 1, top + 1, right - 1, bottom - 1,
                0xFF10131A, 12);
        fillRoundedRect(graphics, left + 2, top + 2, right - 2, 50,
                0xFF1B202B, 11);
        fillRoundedRect(graphics, left + 2, 49, sidebarRight, bottom - 2,
                0xFF151923, 9);
        fillRoundedRect(graphics, 136, 57, right - 8, bottom - 42,
                0xFF202532, 9);
        fillRoundedRect(graphics, 137, 58, right - 9, bottom - 43,
                0xFF171C26, 8);
        fillRoundedRect(graphics, left + 3, top + 2, right - 3, top + 5,
                theme.accent(), 2);

        fillRoundedRect(graphics, 23, 20, 28, 43, theme.accent(), 3);
        graphics.drawString(this.font, "SHADOW", 36, 20, 0xFFF4F2FF);
        graphics.drawString(this.font, "CLIENT", 36, 32, theme.accent());
        graphics.drawString(this.font, "1.21.11  /  FABRIC", 111, 27, 0xFF8992A5);
        graphics.drawString(this.font, category.toUpperCase(Locale.ROOT), 150, 18, 0xFFF4F2FF);
        graphics.drawString(this.font, "MODULES  /  SETTINGS", 150, 32, 0xFF8992A5);
        fillRoundedRect(graphics, right - 125, 20, right - 17, 40,
                0xFF2A3040, 9);
        fillRoundedRect(graphics, right - 116, 27, right - 109, 34,
                theme.accent(), 3);
        graphics.drawString(this.font, "CLICKGUI  ACTIVE", right - 102, 27,
                theme.accentSecondary());

        renderControlGroups(graphics, theme);

        switch (category) {
            case "Home" -> renderHome(graphics, theme);
            case "Combat" -> renderCombat(graphics, theme);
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

        graphics.drawString(this.font, "O  MENU", 142, this.height - 28, 0xFF929BAC);
        graphics.drawString(this.font, "ESC  CLOSE", 211, this.height - 28, 0xFF929BAC);
        graphics.drawString(this.font, "THEME  " + theme.name().toUpperCase(Locale.ROOT),
                right - 154, this.height - 28, theme.accentSecondary());

        super.render(graphics, mouseX, mouseY, partialTick);
        renderKryptonButtonSkins(graphics, mouseX, mouseY, theme);
    }

    /** Draws rounded horizontal trays behind rows of related module/settings controls. */
    private void renderControlGroups(GuiGraphics graphics, AmethystFinderUiConfig.Theme theme) {
        Map<Integer, List<Button>> rows = new HashMap<>();
        for (var child : children()) {
            if (!(child instanceof Button button) || button.getX() < 130
                    || button.getY() > this.height - 38) {
                continue;
            }
            rows.computeIfAbsent(button.getY(), ignored -> new ArrayList<>()).add(button);
        }

        for (Map.Entry<Integer, List<Button>> entry : rows.entrySet()) {
            List<Button> row = entry.getValue();
            row.sort(Comparator.comparingInt(Button::getX));
            int x1 = row.get(0).getX() - 5;
            int y1 = entry.getKey() - 4;
            int x2 = row.stream().mapToInt(b -> b.getX() + b.getWidth()).max().orElse(x1) + 5;
            int y2 = row.stream().mapToInt(b -> b.getY() + b.getHeight()).max().orElse(y1) + 4;

            if (category.equals("Sounds") && entry.getKey() >= 94
                    && entry.getKey() < 94 + SOUND_PAGE_SIZE * 26) {
                x2 = this.width - 25;
            }

            fillRoundedRect(graphics, x1, y1 + 1, x2, y2 + 1, 0x68000000, 9);
            fillRoundedRect(graphics, x1, y1, x2, y2, 0xFF303848, 9);
            fillRoundedRect(graphics, x1 + 1, y1 + 1, x2 - 1, y2 - 1,
                    0xFF1D232F, 8);
            fillRoundedRect(graphics, x1 + 2, y1 + 5, x1 + 4, y2 - 5,
                    theme.accent(), 1);
        }
    }

    /** Custom rounded button skins keep vanilla hitboxes and click behaviour intact. */
    private void renderKryptonButtonSkins(GuiGraphics graphics, int mouseX, int mouseY,
                                           AmethystFinderUiConfig.Theme theme) {
        for (var child : children()) {
            if (!(child instanceof Button button)) continue;

            int x = button.getX();
            int y = button.getY();
            int width = button.getWidth();
            int height = button.getHeight();
            String rawLabel = button.getMessage().getString();
            boolean hovered = mouseX >= x && mouseX < x + width
                    && mouseY >= y && mouseY < y + height;

            boolean selected = rawLabel.startsWith("»");
            boolean enabled = rawLabel.endsWith(": ON") || rawLabel.equals("ON");
            boolean disabled = rawLabel.endsWith(": OFF") || rawLabel.equals("OFF");
            boolean close = rawLabel.startsWith("Close");

            int border = selected ? theme.accent()
                    : hovered ? theme.accentSecondary() : 0xFF3A4354;
            int fill = selected ? 0xFF302744
                    : enabled ? 0xFF203B35
                    : disabled ? 0xFF252A35
                    : close ? 0xFF3A2630
                    : hovered ? 0xFF30394A : 0xFF252C39;

            fillRoundedRect(graphics, x, y, x + width, y + height, border, 8);
            fillRoundedRect(graphics, x + 1, y + 1, x + width - 1, y + height - 1,
                    fill, 7);

            if (selected) {
                fillRoundedRect(graphics, x + 5, y + 5, x + 8, y + height - 5,
                        theme.accent(), 2);
            }
            if (enabled) {
                fillRoundedRect(graphics, x + width - 10, y + 7,
                        x + width - 5, y + height - 7, 0xFF72E5B0, 3);
            }

            String label = selected ? rawLabel.substring(1).trim() : rawLabel;
            String shown = label;
            int maxTextWidth = width - 18;
            if (font.width(shown) > maxTextWidth) {
                while (shown.length() > 3 && font.width(shown + "…") > maxTextWidth) {
                    shown = shown.substring(0, shown.length() - 1);
                }
                shown += "…";
            }

            int textColour = selected ? 0xFFFFFFFF : 0xFFE8ECF5;
            if (enabled) textColour = 0xFF9AF0C5;
            if (disabled) textColour = 0xFFAAB1C0;
            if (close) textColour = 0xFFFFA0AB;

            int textCenter = x + width / 2 - (enabled ? 2 : 0);
            graphics.drawCenteredString(this.font, shown, textCenter,
                    y + (height - 8) / 2, textColour);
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

    /**
     * Draws a custom skin over vanilla buttons while preserving their normal
     * hit-testing and click behaviour.
     */
    private void renderKryptonButtonSkins(GuiGraphics graphics, int mouseX, int mouseY,
                                           AmethystFinderUiConfig.Theme theme) {
        for (var child : children()) {
            if (!(child instanceof Button button)) continue;

            int x = button.getX();
            int y = button.getY();
            int width = button.getWidth();
            int height = button.getHeight();
            String label = button.getMessage().getString();
            boolean hovered = mouseX >= x && mouseX < x + width
                    && mouseY >= y && mouseY < y + height;

            int background = hovered ? 0xFF303644 : 0xFF222630;
            int border = hovered ? theme.accent() : 0xFF303542;
            boolean selected = label.startsWith("»");
            boolean enabled = label.endsWith(": ON") || label.equals("ON");
            boolean disabled = label.endsWith(": OFF") || label.equals("OFF");

            graphics.fill(x, y, x + width, y + height, border);
            graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1,
                    selected ? 0xFF302744 : background);

            if (selected) {
                graphics.fill(x + 1, y + 1, x + 4, y + height - 1, theme.accent());
            }

            int textColour = selected ? 0xFFFFFFFF : 0xFFE1E5EF;
            if (enabled) textColour = 0xFF69E6A6;
            if (disabled) textColour = 0xFF9299A8;
            if (label.startsWith("Close")) textColour = 0xFFFF8792;

            String shown = label;
            int maxTextWidth = width - 12;
            if (font.width(shown) > maxTextWidth) {
                while (shown.length() > 3 && font.width(shown + "...") > maxTextWidth) {
                    shown = shown.substring(0, shown.length() - 1);
                }
                shown += "...";
            }
            graphics.drawCenteredString(this.font, shown, x + width / 2,
                    y + (height - 8) / 2, textColour);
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
        g.drawString(this.font, "Sus Chunk: " + onOff(SusChunkFinderConfig.isEnabled())
                        + "   Matching containers: " + SusChunkScanner.getSuspiciousChunks().size()
                        + "   Threshold: " + SusChunkFinderConfig.getMinimumCount(),
                x, y + 179, t.accentSecondary());
        g.drawString(this.font, "Sus Chunk counts selected storage blocks in loaded chunks only.",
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
        g.drawString(this.font, "Marker colour and lifetime are configurable below the sound list.",
                x, y + 190, t.muted());
        g.drawString(this.font, "Range " + SoundFinderConfig.getMaxRenderDistance() + " blocks"
                        + "   Lifetime " + SoundFinderConfig.getMarkerLifetimeSeconds() + "s",
                x, y + 206, t.accentSecondary());
        g.drawString(this.font, "Page " + (page + 1) + " / " + pages, x, this.height - 43, t.text());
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
        int x = 140;
        int y = 82;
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
        g.drawString(this.font, "Changes are saved to your local Minecraft config folder.",
                x, y + 78, t.muted());
        g.drawString(this.font, "Scanner markers use client-loaded chunks and client-received sounds only.",
                x, y + 98, t.muted());
    }

    private static String onOff(boolean value) { return value ? "ON" : "OFF"; }

    private record BlockEntry(Block block, String id) {}

}
