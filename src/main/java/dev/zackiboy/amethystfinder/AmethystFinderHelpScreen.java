package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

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
        try {
            renderContent(graphics, mouseX, mouseY, partialTick);
        } catch (Throwable error) {
            AmethystFinderNavigator.showError(error);
        }
    }

    private void renderContent(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 24, 0xFFFF70D2);
        int left = this.width / 2 - 190;
        int y = 58;
        String[] lines = {
                "O - Open the AmethystFinder main menu (rebind in Options > Controls).",
                "M - Toggle the minimap. H - Toggle the combat HUD.",
                "Appearance & Controls - six colour themes, minimap and player-dot options.",
                "Amethyst Finder - scans loaded chunks for fully-grown amethyst clusters.",
                "Block ESP - search registered block types and choose outline colours.",
                "Sound Finder - locate selected spatial sounds played by your client.",
                "World Inspector - live coordinates, chunk, biome, facing and light.",
                "Gear Monitor - durability for held items and armour.",
                "PvP Toolkit - health, armour, hunger, effects, cooldown and visible target info.",
                "Combat HUD - optional combat stats at the top-left of your screen.",
                "Spectator Watch - lists tracked spectator players in your chosen radius.",
                "",
                "Spectator Watch cannot identify players the server has not sent to your client.",
                "No hidden-player discovery, server-data requests, or anti-cheat bypass is used.",
                "The minimap samples only already-loaded chunks and optional visible player entities."
        };
        for (String line : lines) {
            graphics.drawString(this.font, line, left, y, 0xE0E0E0);
            y += 20;
        }
    }
}
