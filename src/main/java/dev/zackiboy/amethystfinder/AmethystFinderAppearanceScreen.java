package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Theme, map and keybind settings. */
public final class AmethystFinderAppearanceScreen extends Screen {
    public AmethystFinderAppearanceScreen() {
        super(Component.literal("Appearance & Controls"));
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 125;
        int top = Math.max(76, this.height / 2 - 74);
        addRenderableWidget(Button.builder(
                Component.literal("Colour theme: " + AmethystFinderUiConfig.theme().name()),
                button -> {
                    AmethystFinderUiConfig.cycleTheme();
                    Minecraft.getInstance().setScreen(new AmethystFinderAppearanceScreen());
                }).bounds(left, top, 250, 24).build());
        addRenderableWidget(Button.builder(
                Component.literal("Minimap: " + (AmethystFinderUiConfig.isMinimapEnabled() ? "ON" : "OFF")),
                button -> {
                    AmethystFinderUiConfig.toggleMinimap();
                    Minecraft.getInstance().setScreen(new AmethystFinderAppearanceScreen());
                }).bounds(left, top + 32, 250, 24).build());
        addRenderableWidget(Button.builder(
                Component.literal("Map entity dots: " + (AmethystFinderUiConfig.isMinimapShowEntities() ? "ON" : "OFF")),
                button -> {
                    AmethystFinderUiConfig.toggleMinimapShowEntities();
                    Minecraft.getInstance().setScreen(new AmethystFinderAppearanceScreen());
                }).bounds(left, top + 64, 250, 24).build());
        addRenderableWidget(Button.builder(Component.literal("Back to main menu"),
                button -> Minecraft.getInstance().setScreen(new AmethystFinderMenuScreen()))
                .bounds(left, top + 108, 250, 22).build());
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
        graphics.fill(this.width / 2 - 160, 42, this.width / 2 + 160,
                this.height - 38, theme.panel());
        graphics.fill(this.width / 2 - 160, 42, this.width / 2 + 160, 44, theme.accent());
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 18, theme.accent());
        graphics.drawCenteredString(this.font,
                "O: " + AmethystFinderKeybinds.openMenuName()
                        + "    M: " + AmethystFinderKeybinds.minimapName()
                        + "    H: " + AmethystFinderKeybinds.combatHudName(),
                this.width / 2, this.height - 64, theme.text());
        graphics.drawCenteredString(this.font, "Change these keys in Options > Controls > AmethystFinder.",
                this.width / 2, this.height - 51, theme.muted());
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
