package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;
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
        graphics.drawString(this.font, "SHADOW CLIENT  /  MOVABLE MENU", 12, 10, 0xFFFFFFFF, true);
        graphics.drawString(this.font,
                "Drag titles to move  |  Click modules to toggle  |  Use the v arrow to expand settings  |  Right Shift to close",
                12, 23, 0xFFC4CCDA, true);

        Minecraft client = Minecraft.getInstance();
        AmethystFinderHud.renderPanels(graphics, client, this.width, this.height, true);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        double mouseX = event.x();
        double mouseY = event.y();
        Minecraft client = Minecraft.getInstance();

        if (event.button() == 0) {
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
            AmethystFinderHud.ModuleHit arrow = AmethystFinderHud.expandArrowAt(
                    mouseX, mouseY, this.width, this.height, client);
            if (arrow != null) {
                if (!doubled) AmethystFinderHud.toggleExpanded(arrow.module().id());
                return true;
            }
            AmethystFinderHud.SettingHit setting = AmethystFinderHud.settingAt(
                    mouseX, mouseY, this.width, this.height, client);
            if (setting != null) {
                if (!doubled) {
                    AmethystFinderHud.activateSetting(setting.moduleId(),
                            setting.settingIndex(), client);
                }
                return true;
            }
            AmethystFinderHud.ModuleHit hit = AmethystFinderHud.moduleAt(
                    mouseX, mouseY, this.width, this.height, client);
            if (hit != null) {
                if (!doubled) AmethystFinderKeybinds.toggleModuleById(hit.module().id(), client);
                return true;
            }
        } else if (event.button() == 1) {
            for (String id : AmethystFinderHud.categoryIds()) {
                if (AmethystFinderHud.isHeaderAt(id, mouseX, mouseY,
                        this.width, this.height, client)) {
                    String category = switch (id) {
                        case "base_finding" -> "Base Finding";
                        case "client" -> "Client";
                        case "render" -> "Render";
                        case "misc" -> "Misc";
                        default -> "Combat";
                    };
                    AmethystFinderMenuScreen.openCategory(this, category);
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
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_RIGHT_SHIFT || event.key() == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        AmethystFinderUiConfig.saveHudPositions();
        Minecraft.getInstance().setScreen(null);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
