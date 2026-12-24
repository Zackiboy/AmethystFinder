package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Small modal key-capture screen used by the floating HUD settings. */
public final class KeybindCaptureScreen extends Screen {
    private final Screen parent;
    private final String moduleId;
    private String status = "Press a key to bind. ESC cancels; BACKSPACE clears.";

    public KeybindCaptureScreen(Screen parent, String moduleId) {
        super(Component.literal("Change Module Keybind"));
        this.parent = parent;
        this.moduleId = moduleId;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            Minecraft.getInstance().setScreen(parent);
            return true;
        }

        int keyCode = event.key();
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
            keyCode = GLFW.GLFW_KEY_UNKNOWN;
        }
        if (keyCode == GLFW.GLFW_KEY_UNKNOWN && event.key() != GLFW.GLFW_KEY_BACKSPACE) {
            status = "That key is not supported. Try another key.";
            return true;
        }

        if (AmethystFinderKeybinds.setModuleKey(moduleId, keyCode)) {
            Minecraft.getInstance().setScreen(parent);
        } else {
            status = "This module does not have a registered keybind.";
        }
        return true;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0xAA080C14);
        int center = width / 2;
        graphics.drawCenteredString(font, title, center, height / 2 - 36, 0xFFFFFFFF);
        graphics.drawCenteredString(font, "Module: " + moduleId.replace('_', ' '),
                center, height / 2 - 14, 0xFF9DBDFF);
        graphics.drawCenteredString(font, status, center, height / 2 + 8, 0xFFE3E8F2);
        graphics.drawCenteredString(font, "Current key: "
                        + AmethystFinderKeybinds.moduleKeyName(moduleId),
                center, height / 2 + 28, 0xFF8794A8);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
