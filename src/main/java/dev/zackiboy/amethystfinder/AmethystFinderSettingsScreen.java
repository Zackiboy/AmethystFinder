package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Settings page for the bounded Amethyst Finder scan. */
public final class AmethystFinderSettingsScreen extends Screen {
    public AmethystFinderSettingsScreen() {
        super(Component.literal("Amethyst Finder"));
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 120;
        int top = this.height / 2 - 20;

        addRenderableWidget(Button.builder(
                Component.literal("Scanning: " + (AmethystFinderConfig.isEnabled() ? "ON" : "OFF")),
                button -> {
                    AmethystFinderConfig.setEnabled(!AmethystFinderConfig.isEnabled());
                    Minecraft.getInstance().setScreen(new AmethystFinderSettingsScreen());
                }).bounds(left, top, 240, 24).build());

        addRenderableWidget(Button.builder(
                Component.literal("Surface circles: "
                        + (AmethystFinderConfig.areMarkersVisible() ? "ON" : "OFF")),
                button -> {
                    AmethystFinderConfig.setMarkersVisible(
                            !AmethystFinderConfig.areMarkersVisible());
                    Minecraft.getInstance().setScreen(new AmethystFinderSettingsScreen());
                }).bounds(left, top + 32, 240, 24).build());

        addRenderableWidget(Button.builder(Component.literal("Back to main menu"),
                button -> Minecraft.getInstance().setScreen(new AmethystFinderMenuScreen()))
                .bounds(left, top + 76, 240, 22).build());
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
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 26, 0xFFFF55CC);
        graphics.drawCenteredString(this.font,
                "Area: 128 x 128 blocks (8 x 8 chunks)",
                this.width / 2, 70, 0xFFFFFF);
        graphics.drawCenteredString(this.font,
                "Depth: Y -64 through Y -40",
                this.width / 2, 86, 0xFFFFFF);
        graphics.drawCenteredString(this.font,
                "Only chunks already loaded by your client are scanned.",
                this.width / 2, 102, 0xB8B8B8);
    }
}
