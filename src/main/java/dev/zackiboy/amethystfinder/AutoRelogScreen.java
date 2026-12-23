package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Configures target server, retry delay and bounded reconnect attempts. */
public final class AutoRelogScreen extends Screen {
    private final Screen parent;
    private EditBox address;
    private EditBox delay;
    private EditBox attempts;
    private String status = "";

    public AutoRelogScreen(Screen parent) {
        super(Component.literal("Shadow Client - Auto Relog"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 160;
        address = new EditBox(this.font, left, 78, 320, 20, Component.literal("Server address"));
        address.setMaxLength(255);
        address.setValue(AutoRelogModules.getTargetAddress());
        address.setHint(Component.literal("Blank = last server you joined"));
        addRenderableWidget(address);

        delay = new EditBox(this.font, left, 132, 148, 20, Component.literal("Delay seconds"));
        delay.setMaxLength(3);
        delay.setValue(Integer.toString(AutoRelogModules.getDelaySeconds()));
        addRenderableWidget(delay);

        attempts = new EditBox(this.font, left + 172, 132, 148, 20, Component.literal("Max attempts"));
        attempts.setMaxLength(2);
        attempts.setValue(Integer.toString(AutoRelogModules.getMaxAttempts()));
        addRenderableWidget(attempts);

        addRenderableWidget(Button.builder(Component.literal("Auto Relog: "
                        + (AutoRelogModules.isEnabled() ? "ON" : "OFF")),
                button -> {
                    AutoRelogModules.setEnabled(!AutoRelogModules.isEnabled());
                    Minecraft.getInstance().setScreen(new AutoRelogScreen(parent));
                }).bounds(left, 174, 148, 22).build());

        addRenderableWidget(Button.builder(Component.literal("Save settings"), button -> save())
                .bounds(left + 172, 174, 148, 22).build());

        addRenderableWidget(Button.builder(Component.literal("Done"), button ->
                Minecraft.getInstance().setScreen(parent))
                .bounds(this.width / 2 - 46, this.height - 42, 92, 22).build());
    }

    private void save() {
        int delayValue;
        int attemptValue;
        try {
            delayValue = Integer.parseInt(delay.getValue().trim());
            attemptValue = Integer.parseInt(attempts.getValue().trim());
        } catch (NumberFormatException exception) {
            status = "Delay and attempts must be whole numbers.";
            return;
        }
        if (delayValue < 2 || delayValue > 120 || attemptValue < 1 || attemptValue > 20) {
            status = "Delay: 2-120 seconds. Attempts: 1-20.";
            return;
        }
        String serverAddress = address.getValue().trim();
        if (!serverAddress.isEmpty()
                && !net.minecraft.client.multiplayer.resolver.ServerAddress.isValidAddress(serverAddress)) {
            status = "Enter a valid hostname or hostname:port.";
            return;
        }
        AutoRelogModules.setTargetAddress(serverAddress);
        AutoRelogModules.setDelaySeconds(delayValue);
        AutoRelogModules.setMaxAttempts(attemptValue);
        status = serverAddress.isBlank()
                ? "Saved. It will use the last multiplayer server."
                : "Saved. Target: " + serverAddress;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xE6101420);
        int left = this.width / 2 - 160;
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 26, 0xFFFFFFFF);
        graphics.drawString(this.font, "SERVER TO REJOIN", left, 61, 0xFFB8C4D8);
        graphics.drawString(this.font, "Blank uses the last multiplayer server you joined.", left, 103, 0xFF9AA6B8);
        graphics.drawString(this.font, "RETRY DELAY (2-120s)", left, 115, 0xFFB8C4D8);
        graphics.drawString(this.font, "MAX ATTEMPTS (1-20)", left + 172, 115, 0xFFB8C4D8);
        graphics.drawString(this.font, "Only retries unexpected disconnects; normal Minecraft login checks still apply.",
                left, 216, 0xFF9AA6B8);
        graphics.drawString(this.font, "Stops on ban/whitelist restriction messages and after the attempt limit.",
                left, 232, 0xFF9AA6B8);
        if (!status.isBlank()) graphics.drawString(this.font, status, left, 258, 0xFFFFC66D);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        if (event.key() == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
            Minecraft.getInstance().setScreen(parent);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
