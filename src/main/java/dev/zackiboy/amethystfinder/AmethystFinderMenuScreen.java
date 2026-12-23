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
    private final Map<Button, String> buttonLabels = new IdentityHashMap<>();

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
        int sidebarX = 18;
        int sidebarY = 62;
        int sidebarWidth = 98;
        int sidebarStep = Math.max(17, Math.min(24, (this.height - 100) / CATEGORIES.length));

        for (int i = 0; i < CATEGORIES.length; i++) {
            String item = CATEGORIES[i];
            int y = sidebarY + i * sidebarStep;
            addTextButton(Button.builder(Component.literal(
                            (item.equals(category) ? "» " : "") + item),
                    button -> switchTo(item))
                    .bounds(sidebarX, y, sidebarWidth, 22).build());
        }

        int contentX = 150;
        int contentWidth = Math.max(1, this.width - contentX - 24);
        int rowY = 94;
        int maxRows = switch (category) {
            case "Bases" -> 7;
            case "Combat" -> 6;
            case "World", "Visuals" -> 5;
            case "Home", "Utility" -> 3;
            case "Settings" -> 2;
            default -> 3;
        };
        int rowStep = Math.max(22, Math.min(32,
                (this.height - rowY - 68) / Math.max(1, maxRows - 1)));
        int halfWidth = Math.max(1, (contentWidth - 12) / 2);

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

        addTextButton(Button.builder(Component.literal("Close  [ESC]"),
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
            int rowY = y + row * 26;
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
                .bounds(x, 62, presetWidth, 20).build());
        addTextButton(Button.builder(Component.literal("Containers"),
                button -> { SoundFinderConfig.applyPreset(SoundFinderConfig.Preset.CONTAINERS); refresh(); })
                .bounds(x + presetWidth + 4, 62, presetWidth, 20).build());
        addTextButton(Button.builder(Component.literal("Interactables"),
                button -> { SoundFinderConfig.applyPreset(SoundFinderConfig.Preset.INTERACTABLES); refresh(); })
                .bounds(x + (presetWidth + 4) * 2, 62, presetWidth, 20).build());
        addTextButton(Button.builder(Component.literal("All"),
                button -> { SoundFinderConfig.setAll(true); refresh(); })
                .bounds(x + (presetWidth + 4) * 3, 62, presetWidth, 20).build());
        addTextButton(Button.builder(Component.literal("None"),
                button -> { SoundFinderConfig.setAll(false); refresh(); })
                .bounds(x + (presetWidth + 4) * 4, 62, presetWidth, 20).build());

        for (int i = start; i < end; i++) {
            String id = SoundFinderConfig.getSoundIds().get(i);
            int rowY = y + (i - start) * 26;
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

    private void addToggle(String label, boolean enabled, int x, int y, int width, Runnable action) {
        addTextButton(Button.builder(Component.literal(label + ": " + (enabled ? "ON" : "OFF")),
                button -> { action.run(); refresh(); })
                .bounds(x, y, width, 22).build());
    }

    private void addAction(String label, int x, int y, int width, Runnable action) {
        addTextButton(Button.builder(Component.literal(label),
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

        // The window has a quiet base surface, but no outlined module/settings cards.
        fillRoundedRect(graphics, left, top, right, bottom, 0xE910131A, 12);
        fillRoundedRect(graphics, left + 2, top + 2, right - 2, 50,
                0xFF1B202B, 10);

        fillRoundedRect(graphics, 23, 20, 28, 43, theme.accent(), 3);
        graphics.drawString(this.font, "SHADOW", 36, 20, 0xFFF4F2FF);
        graphics.drawString(this.font, "CLIENT", 36, 32, theme.accent());
        graphics.drawString(this.font, "1.21.11  /  FABRIC", 111, 27, 0xFF8992A5);
        graphics.drawString(this.font, category.toUpperCase(Locale.ROOT), 150, 18, 0xFFF4F2FF);
        graphics.drawString(this.font, "MODULES  /  SETTINGS", 150, 32, 0xFF8992A5);
        fillRoundedRect(graphics, right - 116, 27, right - 109, 34,
                theme.accent(), 3);
        graphics.drawString(this.font, "CLICKGUI  ACTIVE", right - 102, 27,
                theme.accentSecondary());


        switch (category) {
            // In module categories the clickable labels are the content; no
            // second status-text layer is drawn underneath them.
            case "Blocks" -> renderBlocks(graphics, theme);
            case "Sounds" -> renderSounds(graphics, theme);
            case "Gear" -> renderGear(graphics, theme);
            default -> { }
        }

        graphics.drawString(this.font, "O  MENU", 142, this.height - 28, 0xFF929BAC);
        graphics.drawString(this.font, "ESC  CLOSE", 211, this.height - 28, 0xFF929BAC);
        graphics.drawString(this.font, "THEME  " + theme.name().toUpperCase(Locale.ROOT),
                right - 154, this.height - 28, theme.accentSecondary());

        super.render(graphics, mouseX, mouseY, partialTick);
        renderTextOnlyControls(graphics, mouseX, mouseY, theme);
    }

    /** Draw controls as labels only: no fills, cards, borders, or duplicate vanilla text. */
    private void renderTextOnlyControls(GuiGraphics graphics, int mouseX, int mouseY,
                                         AmethystFinderUiConfig.Theme theme) {
        for (var child : children()) {
            if (!(child instanceof Button button)) continue;

            int x = button.getX();
            int y = button.getY();
            int width = button.getWidth();
            int height = button.getHeight();
            String rawLabel = buttonLabels.getOrDefault(button, "");
            boolean hovered = mouseX >= x && mouseX < x + width
                    && mouseY >= y && mouseY < y + height;

            boolean selected = rawLabel.startsWith("»");
            boolean enabled = rawLabel.endsWith(": ON") || rawLabel.equals("ON");
            boolean disabled = rawLabel.endsWith(": OFF") || rawLabel.equals("OFF");
            boolean close = rawLabel.startsWith("Close");

            String label = selected ? rawLabel.substring(1).trim() : rawLabel;
            String shown = label;
            int maxTextWidth = Math.max(8, width - 14);
            while (!shown.isEmpty()
                    && this.font.width(shown + (shown.equals(label) ? "" : "…")) > maxTextWidth) {
                shown = shown.substring(0, shown.length() - 1);
            }
            if (!shown.equals(label)) shown += "…";

            int colour = selected ? theme.accent()
                    : hovered ? theme.accentSecondary()
                    : enabled ? 0xFF91E8B9
                    : disabled ? 0xFF9AA4B5
                    : close ? 0xFFFF9AA8
                    : theme.text();

            int leftInset = x < 130 ? 7 : 5;
            boolean pageControl = rawLabel.equals("Previous") || rawLabel.equals("Next");
            int minY = close || pageControl ? this.height - 62 : 54;
            int maxY = close ? this.height - 9
                    : pageControl ? this.height - 42 : this.height - 42;
            // Keep main content inside its viewport; footer actions use their own strip.
            if (x < 12 || x + width > this.width - 12
                    || y < minY || y + height > maxY) {
                continue;
            }
            graphics.drawString(this.font, shown, x + leftInset,
                    y + (height - 8) / 2, colour);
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
        int contentWidth = Math.max(1, this.width - 174);
        int toggleWidth = Math.min(58, Math.max(42, contentWidth / 5));
        int colourWidth = Math.min(82, Math.max(58, contentWidth / 4));
        int labelX = x + toggleWidth + 8;
        int labelRight = x + contentWidth - colourWidth - 8;
        int maxLabelWidth = Math.max(16, labelRight - labelX);

        g.drawString(this.font, "PAGE " + (page + 1) + " / " + pages
                + "   ENABLED " + BlockEspConfig.enabledBlocks().size(), x, 78, t.accentSecondary());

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
            int rowTop = 94 + (i - start) * 26;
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
        int x = 140;
        g.drawString(this.font, "ENABLED EVENTS " + SoundFinderConfig.getEnabledCount()
                + "   PAGE " + (page + 1) + " / " + pages, x, 78, t.accentSecondary());

        for (int i = start; i < end; i++) {
            String id = SoundFinderConfig.getSoundIds().get(i);
            String shown = id;
            int maxWidth = Math.max(20, this.width - x - 78);
            while (!shown.isEmpty()
                    && this.font.width(shown + (shown.equals(id) ? "" : "…")) > maxWidth) {
                shown = shown.substring(0, shown.length() - 1);
            }
            if (!shown.equals(id)) shown += "…";
            int rowTop = 94 + (i - start) * 26;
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
