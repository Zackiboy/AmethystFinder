package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Visible fallback when a module cannot initialize, instead of crashing on navigation. */
public final class AmethystFinderErrorScreen extends Screen {
    private final String details;

    public AmethystFinderErrorScreen(Throwable error) {
        super(Component.literal("AmethystFinder - Module Error"));
        String message = error.getMessage();
        this.details = error.getClass().getSimpleName() + (message == null ? "" : ": " + message);
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Back to main menu"),
                button -> Minecraft.getInstance().setScreen(new AmethystFinderMenuScreen()))
                .bounds(this.width / 2 - 100, this.height - 44, 200, 22).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 30, 0xFFFF5555);
        graphics.drawCenteredString(this.font, "A module failed while opening. Minecraft is still running.",
                this.width / 2, this.height / 2 - 18, 0xFFFFFFFF);
        String line = details.length() > 100 ? details.substring(0, 97) + "..." : details;
        graphics.drawCenteredString(this.font, line, this.width / 2, this.height / 2 + 2, 0xFFFFAA88);
        graphics.drawCenteredString(this.font, "Copy this error text or send the latest crash report for a precise fix.",
                this.width / 2, this.height / 2 + 22, 0xFFB9C6D8);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
