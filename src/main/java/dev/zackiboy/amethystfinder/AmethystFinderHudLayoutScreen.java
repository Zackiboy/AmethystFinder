package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Lets the player drag category panels to their preferred screen positions. */
public final class AmethystFinderHudLayoutScreen extends Screen {
    private String draggingId;
    private double dragOffsetX;
    private double dragOffsetY;

    public AmethystFinderHudLayoutScreen() {
        super(Component.literal("Shadow Client HUD Layout"));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xA9000000);
        graphics.drawString(this.font, "HUD LAYOUT EDITOR", 12, 10, 0xFFFFFFFF, true);
        graphics.drawString(this.font,
                "Drag a category title bar to move it. Press ESC when finished.",
                12, 23, 0xFFC4CCDA, true);

        Minecraft client = Minecraft.getInstance();
        AmethystFinderHud.renderPanels(graphics, client, this.width, this.height, true);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (event.button() == 0) {
            Minecraft client = Minecraft.getInstance();
            for (String id : AmethystFinderHud.categoryIds()) {
                if (AmethystFinderHud.isHeaderAt(id, mouseX, mouseY,
                        this.width, this.height, client)) {
                    draggingId = id;
                    dragOffsetX = mouseX - AmethystFinderHud.panelX(
                            id, this.width, this.height, client);
                    dragOffsetY = mouseY - AmethystFinderHud.panelY(
                            id, this.width, this.height, client);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (draggingId != null && event.button() == 0) {
            int panelWidth = AmethystFinderHud.panelWidth();
            int panelHeight = AmethystFinderHud.panelHeight(draggingId, Minecraft.getInstance());
            int x = (int) Math.round(event.x() - dragOffsetX);
            int y = (int) Math.round(event.y() - dragOffsetY);
            x = Math.max(0, Math.min(Math.max(0, this.width - panelWidth), x));
            y = Math.max(0, Math.min(Math.max(0, this.height - panelHeight), y));
            AmethystFinderUiConfig.setHudPanelPosition(draggingId, x, y);
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == 0 && draggingId != null) {
            draggingId = null;
            AmethystFinderUiConfig.saveHudPositions();
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public void onClose() {
        AmethystFinderUiConfig.saveHudPositions();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
