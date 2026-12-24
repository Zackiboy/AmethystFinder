package dev.zackiboy.amethystfinder;

import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/** Editor for a saved sequence of Minecraft keybind presses and timings. */
public final class MacroScreen extends Screen {
    private final String initialStatus;
    private String status;
    private boolean waitingForKey;
    private EditBox holdInput;
    private EditBox waitInput;

    public MacroScreen() {
        this("");
    }

    private MacroScreen(String status) {
        super(Component.literal("Shadow Client - Macro"));
        this.initialStatus = status;
        this.status = status;
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 175;
        holdInput = new EditBox(this.font, left, 57, 72, 20,
                Component.literal("Hold ticks"));
        holdInput.setMaxLength(5);
        holdInput.setValue("2");
        holdInput.setHint(Component.literal("1+"));
        addRenderableWidget(holdInput);

        waitInput = new EditBox(this.font, left + 82, 57, 72, 20,
                Component.literal("Wait ticks"));
        waitInput.setMaxLength(5);
        waitInput.setValue("2");
        waitInput.setHint(Component.literal("0+"));
        addRenderableWidget(waitInput);

        addRenderableWidget(Button.builder(Component.literal("Add key"), button -> {
            waitingForKey = true;
            status = "Press any keyboard key used by Minecraft. Escape cancels.";
            setFocused(null);
        }).bounds(left + 164, 57, 98, 20).build());

        addRenderableWidget(Button.builder(
                Component.literal("Loop: " + (MacroModule.isLooping() ? "ON" : "OFF")),
                button -> {
                    MacroModule.toggleLoop();
                    Minecraft.getInstance().setScreen(new MacroScreen("Loop setting saved."));
                }).bounds(left + 268, 57, 82, 20).build());

        List<MacroModule.Step> steps = MacroModule.steps();
        for (int i = 0; i < steps.size(); i++) {
            final int index = i;
            int y = 118 + i * 15;
            addRenderableWidget(Button.builder(Component.literal("X"), button -> {
                MacroModule.removeStep(index);
                Minecraft.getInstance().setScreen(new MacroScreen("Step removed."));
            }).bounds(left + 305, y - 2, 28, 14).build());
        }

        addRenderableWidget(Button.builder(Component.literal("Start"),
                        button -> {
                            MacroModule.start(Minecraft.getInstance());
                            if (MacroModule.isEnabled()) Minecraft.getInstance().setScreen(null);
                        })
                .bounds(left, this.height - 34, 76, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Stop"),
                        button -> MacroModule.stop())
                .bounds(left + 82, this.height - 34, 64, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Clear"),
                        button -> {
                            MacroModule.clearSteps();
                            Minecraft.getInstance().setScreen(new MacroScreen("All steps cleared."));
                        })
                .bounds(left + 152, this.height - 34, 66, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Done"),
                        button -> Minecraft.getInstance().setScreen(new AmethystFinderHudLayoutScreen()))
                .bounds(left + 274, this.height - 34, 76, 20).build());
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (waitingForKey) {
            int keyCode = event.key();
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                waitingForKey = false;
                status = "Key capture cancelled.";
                return true;
            }
            if (keyCode <= 0) {
                status = "That key cannot be captured. Try another key.";
                return true;
            }
            int hold = parseTicks(holdInput.getValue(), 2, 1);
            int wait = parseTicks(waitInput.getValue(), 2, 0);
            boolean added = MacroModule.addStep(keyCode, hold, wait);
            waitingForKey = false;
            status = added
                    ? "Added " + keyName(keyCode) + "  |  " + hold + " hold ticks, " + wait + " wait ticks."
                    : "Maximum of " + MacroModule.maxSteps() + " steps reached.";
            Minecraft.getInstance().setScreen(new MacroScreen(status));
            return true;
        }

        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            Minecraft.getInstance().setScreen(new AmethystFinderHudLayoutScreen());
            return true;
        }
        return super.keyPressed(event);
    }

    private static int parseTicks(String value, int fallback, int minimum) {
        try {
            int parsed = Integer.parseInt(value.trim());
            return Math.max(minimum, Math.min(MacroModule.maxTicks(), parsed));
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private static String keyName(int keyCode) {
        return InputConstants.Type.KEYSYM.getOrCreate(keyCode).getDisplayName().getString();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xE6101420);
        int left = this.width / 2 - 175;
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 18, 0xFFFFFFFF);
        graphics.drawString(this.font,
                "Build a sequence from Minecraft keyboard controls. 20 steps max.",
                left, 37, 0xFFB8C4D8);
        graphics.drawString(this.font, "Hold", left, 47, 0xFFB8C4D8);
        graphics.drawString(this.font, "Wait", left + 82, 47, 0xFFB8C4D8);
        graphics.drawString(this.font, "1 tick = 0.05 seconds", left + 164, 47, 0xFF8492A8);

        if (!status.isEmpty()) {
            graphics.drawString(this.font, status, left, 87, 0xFFFFC66D);
        } else {
            graphics.drawString(this.font,
                    MacroModule.isEnabled() ? "Status: RUNNING" : "Status: STOPPED",
                    left, 87, MacroModule.isEnabled() ? 0xFF66E5A0 : 0xFF9AA6B8);
        }

        List<MacroModule.Step> steps = MacroModule.steps();
        if (steps.isEmpty()) {
            graphics.drawString(this.font, "No steps yet. Set timings, choose Add key, then press a key.",
                    left, 115, 0xFF9AA6B8);
        }
        for (int i = 0; i < steps.size(); i++) {
            MacroModule.Step step = steps.get(i);
            int y = 118 + i * 15;
            String label = (i + 1) + ". " + keyName(step.keyCode())
                    + "   hold " + step.holdTicks() + "t   wait " + step.waitTicks() + "t";
            graphics.drawString(this.font, label, left, y, 0xFFE0E6F0);
        }

        graphics.drawString(this.font,
                "Start runs once unless Loop is ON. Stop releases the current key.",
                left, this.height - 50, 0xFF8492A8);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
