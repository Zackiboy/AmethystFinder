package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** In-game guide to AmethystFinder features and controls. */
public final class AmethystFinderHelpScreen extends Screen {
    public AmethystFinderHelpScreen() {
        super(Component.literal("AmethystFinder Help"));
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Back to main menu"),
                button -> Minecraft.getInstance().setScreen(new AmethystFinderMenuScreen()))
                .bounds(this.width / 2 - 110, this.height - 38, 220, 22).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 24, 0xFFFF55CC);

        int left = this.width / 2 - 190;
        int y = 58;
        String[] lines = {
                "O  - Open the AmethystFinder main menu.",
                "Amethyst Finder - scans an 8 x 8 chunk area around you at Y -64 to -40.",
                "Pink circles - mark chunks where a fully-grown amethyst cluster was seen.",
                "Block ESP - search registered block types, toggle each one and set its colour.",
                "Sound Finder - choose sounds and view short-lived markers for sounds you hear.",
                "World Inspector - live position, chunk, biome, direction and light information.",
                "Gear Monitor - durability and remaining percentage for held items and armour.",
                "Note blocks, chests, ender chests, barrels and other interactables have presets.",
                "",
                "Sound markers use only spatial sounds played by your client.",
                "They do not reveal silent containers or inspect unloaded chunks.",
                "On multiplayer servers, use highlighting features only when the server permits them."
        };

        for (String line : lines) {
            graphics.drawString(this.font, line, left, y, 0xE0E0E0);
            y += 20;
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
