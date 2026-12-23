package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Two-column launcher for all AmethystFinder modules. */
public final class AmethystFinderMenuScreen extends Screen {
    private final Screen parent;

    public AmethystFinderMenuScreen() {
        this(null);
    }

    public AmethystFinderMenuScreen(Screen parent) {
        super(Component.literal("AmethystFinder"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int gap = 10;
        int buttonWidth = Math.min(190, (this.width - 64 - gap) / 2);
        int totalWidth = buttonWidth * 2 + gap;
        int left = this.width / 2 - totalWidth / 2;
        int right = left + buttonWidth + gap;
        int top = Math.max(48, Math.min(86, (this.height - 170) / 2));
        int step = 28;

        addModuleButton("Amethyst Finder", left, top, buttonWidth,
                () -> AmethystFinderNavigator.open(AmethystFinderSettingsScreen::new));
        addModuleButton("Block ESP", right, top, buttonWidth,
                () -> AmethystFinderNavigator.open(BlockEspScreen::new));
        addModuleButton("Sound Finder", left, top + step, buttonWidth,
                () -> AmethystFinderNavigator.open(SoundFinderScreen::new));
        addModuleButton("World Inspector", right, top + step, buttonWidth,
                () -> AmethystFinderNavigator.open(AmethystFinderWorldInspectorScreen::new));
        addModuleButton("Gear Monitor", left, top + step * 2, buttonWidth,
                () -> AmethystFinderNavigator.open(AmethystFinderGearScreen::new));
        addModuleButton("PvP Toolkit", right, top + step * 2, buttonWidth,
                () -> AmethystFinderNavigator.open(AmethystFinderPvpToolkitScreen::new));
        addModuleButton("Spectator Watch", left, top + step * 3, buttonWidth,
                () -> AmethystFinderNavigator.open(AmethystFinderSpectatorWatchScreen::new));
        addModuleButton("Help and Controls", right, top + step * 3, buttonWidth,
                () -> AmethystFinderNavigator.open(AmethystFinderHelpScreen::new));
        addModuleButton("PvP Utilities", left, top + step * 4, buttonWidth,
                () -> AmethystFinderNavigator.open(AmethystFinderCombatModulesScreen::new));
        addModuleButton("Appearance & Controls", right, top + step * 4, buttonWidth,
                () -> AmethystFinderNavigator.open(AmethystFinderAppearanceScreen::new));

        addRenderableWidget(Button.builder(Component.literal("Close"),
                button -> Minecraft.getInstance().setScreen(parent))
                .bounds(this.width / 2 - 90, this.height - 31, 180, 20).build());
    }

    private void addModuleButton(String label, int x, int y, int width, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), button -> action.run())
                .bounds(x, y, width, 23).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        try {
            renderContent(graphics, mouseX, mouseY, partialTick);
        } catch (Throwable error) {
            AmethystFinderNavigator.showError(error);
        }
    }

    private void renderContent(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        AmethystFinderUiConfig.Theme theme = AmethystFinderUiConfig.theme();
        graphics.fill(0, 0, this.width, this.height, theme.background());
        graphics.fill(24, 58, this.width - 24, this.height - 29, theme.panel());
        graphics.fill(24, 58, this.width - 24, 61, theme.accent());
        graphics.fill(24, 62, 28, this.height - 39, theme.accentSecondary());
        graphics.drawCenteredString(this.font, "AMETHYST FINDER", this.width / 2, 18, theme.accent());
        graphics.drawCenteredString(this.font,
                "CLIENT TOOLKIT  /  SCANNERS  /  COMBAT  /  WORLD INFO",
                this.width / 2, 38, theme.muted());
        graphics.drawString(this.font, "MODULES", 42, 70, theme.accentSecondary());
        graphics.drawCenteredString(this.font,
                "Amethyst: " + (AmethystFinderConfig.isEnabled() ? "ON" : "OFF")
                        + "    Sound filters: " + SoundFinderConfig.getEnabledCount(),
                this.width / 2, this.height - 47, theme.text());
        graphics.drawCenteredString(this.font,
                "Theme: " + theme.name() + "    Map: "
                        + (AmethystFinderUiConfig.isMinimapEnabled() ? "ON" : "OFF")
                        + "    O: " + AmethystFinderKeybinds.openMenuName()
                        + "    M: " + AmethystFinderKeybinds.minimapName(),
                this.width / 2, this.height - 35, theme.muted());
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
