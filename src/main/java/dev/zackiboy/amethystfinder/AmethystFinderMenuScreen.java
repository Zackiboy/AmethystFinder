package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Central menu for all AmethystFinder features. */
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
        int buttonWidth = 250;
        int left = this.width / 2 - buttonWidth / 2;
        int top = Math.max(64, this.height / 2 - 116);
        int step = 29;

        addRenderableWidget(Button.builder(Component.literal("Amethyst Finder"),
                button -> Minecraft.getInstance().setScreen(new AmethystFinderSettingsScreen()))
                .bounds(left, top, buttonWidth, 24).build());

        addRenderableWidget(Button.builder(Component.literal("Block ESP"),
                button -> Minecraft.getInstance().setScreen(new BlockEspScreen()))
                .bounds(left, top + step, buttonWidth, 24).build());

        addRenderableWidget(Button.builder(Component.literal("Sound Finder"),
                button -> Minecraft.getInstance().setScreen(new SoundFinderScreen()))
                .bounds(left, top + step * 2, buttonWidth, 24).build());

        addRenderableWidget(Button.builder(Component.literal("World Inspector"),
                button -> Minecraft.getInstance().setScreen(new AmethystFinderWorldInspectorScreen()))
                .bounds(left, top + step * 3, buttonWidth, 24).build());

        addRenderableWidget(Button.builder(Component.literal("Gear Durability Monitor"),
                button -> Minecraft.getInstance().setScreen(new AmethystFinderGearScreen()))
                .bounds(left, top + step * 4, buttonWidth, 24).build());

        addRenderableWidget(Button.builder(Component.literal("Help and controls"),
                button -> Minecraft.getInstance().setScreen(new AmethystFinderHelpScreen()))
                .bounds(left, top + step * 5, buttonWidth, 24).build());

        addRenderableWidget(Button.builder(Component.literal("Close"),
                button -> Minecraft.getInstance().setScreen(parent))
                .bounds(left, this.height - 30, buttonWidth, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 24, 0xFFFF55CC);
        graphics.drawCenteredString(this.font,
                "Amethyst scanning, block highlighting, sound tracking and extra tools",
                this.width / 2, 43, 0xD0D0D0);

        int enabledSounds = SoundFinderConfig.getEnabledCount();
        String amethyst = AmethystFinderConfig.isEnabled() ? "ON" : "OFF";
        graphics.drawCenteredString(this.font,
                "Amethyst: " + amethyst + "   |   Sound events selected: "
                        + enabledSounds + "   |   Open menu: O",
                this.width / 2, this.height - 48, 0xB8B8B8);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
