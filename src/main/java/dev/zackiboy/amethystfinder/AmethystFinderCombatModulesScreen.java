package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Defensive and inventory helper modules. */
public final class AmethystFinderCombatModulesScreen extends Screen {
    public AmethystFinderCombatModulesScreen() {
        super(Component.literal("PvP Utility Modules"));
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 118;
        int top = 84;
        addRenderableWidget(Button.builder(
                Component.literal("Surround: " + (CombatModules.isSurroundEnabled() ? "ON" : "OFF")),
                button -> {
                    CombatModules.setSurroundEnabled(!CombatModules.isSurroundEnabled());
                    Minecraft.getInstance().setScreen(new AmethystFinderCombatModulesScreen());
                }).bounds(left, top, 236, 24).build());
        addRenderableWidget(Button.builder(
                Component.literal("Block Refill: " + (AutoRefill.isEnabled() ? "ON" : "OFF")),
                button -> {
                    AutoRefill.setEnabled(!AutoRefill.isEnabled());
                    Minecraft.getInstance().setScreen(new AmethystFinderCombatModulesScreen());
                }).bounds(left, top + 34, 236, 24).build());
        addRenderableWidget(Button.builder(Component.literal("Back to main menu"),
                button -> Minecraft.getInstance().setScreen(new AmethystFinderMenuScreen()))
                .bounds(left, top + 82, 236, 22).build());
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
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 25, 0xFFFF70D2);
        graphics.drawCenteredString(this.font, "Defensive and inventory utilities for your private server.",
                this.width / 2, 48, 0xFFB9C6D8);
        graphics.drawCenteredString(this.font, "Surround places obsidian beside you when valid support blocks exist.",
                this.width / 2, this.height - 62, 0xFFB9C6D8);
        graphics.drawCenteredString(this.font, "Block Refill tops up common building blocks only.",
                this.width / 2, this.height - 47, 0xFFB9C6D8);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
