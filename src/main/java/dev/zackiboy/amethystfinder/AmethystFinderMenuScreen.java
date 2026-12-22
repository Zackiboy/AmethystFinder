package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Central menu for all AmethystFinder features. */
public final class AmethystFinderMenuScreen extends Screen {
    public AmethystFinderMenuScreen() {
        super(Component.literal("AmethystFinder"));
    }

    @Override
    protected void init() {
        int buttonWidth = 250;
        int left = this.width / 2 - buttonWidth / 2;
        int top = Math.max(82, this.height / 2 - 75);

        addRenderableWidget(Button.builder(Component.literal("Amethyst Finder"),
                button -> Minecraft.getInstance().setScreen(new AmethystFinderSettingsScreen()))
                .bounds(left, top, buttonWidth, 26).build());

        addRenderableWidget(Button.builder(Component.literal("Block ESP"),
                button -> Minecraft.getInstance().setScreen(new BlockEspScreen()))
                .bounds(left, top + 34, buttonWidth, 26).build());

        addRenderableWidget(Button.builder(Component.literal("Sound Finder"),
                button -> Minecraft.getInstance().setScreen(new SoundFinderScreen()))
                .bounds(left, top + 68, buttonWidth, 26).build());

        addRenderableWidget(Button.builder(Component.literal("Help and controls"),
                button -> Minecraft.getInstance().setScreen(new AmethystFinderHelpScreen()))
                .bounds(left, top + 102, buttonWidth, 26).build());

        addRenderableWidget(Button.builder(Component.literal("Close"),
                button -> Minecraft.getInstance().setScreen(null))
                .bounds(left, this.height - 34, buttonWidth, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 28, 0xFFFF55CC);
        graphics.drawCenteredString(this.font,
                "Amethyst scanning, block highlighting, sound tracking and help",
                this.width / 2, 48, 0xD0D0D0);

        int enabledSounds = 0;
        for (String id : SoundFinderConfig.getSoundIds()) {
            if (SoundFinderConfig.isEnabled(id)) {
                enabledSounds++;
            }
        }
        String amethyst = AmethystFinderConfig.isEnabled() ? "ON" : "OFF";
        graphics.drawCenteredString(this.font,
                "Amethyst: " + amethyst + "   |   Sound events selected: "
                        + enabledSounds + "   |   Open menu: O",
                this.width / 2, this.height - 52, 0xB8B8B8);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
