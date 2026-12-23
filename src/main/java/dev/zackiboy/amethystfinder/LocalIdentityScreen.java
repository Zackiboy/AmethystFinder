package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Editor for the local display alias and the currently-online skin source. */
public final class LocalIdentityScreen extends Screen {
    private final Screen parent;
    private EditBox nickname;
    private EditBox skinSource;
    private String status = "";

    public LocalIdentityScreen(Screen parent) {
        super(Component.literal("Shadow Client - Local Identity"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 150;
        nickname = new EditBox(this.font, left, 72, 300, 20, Component.literal("Local nickname"));
        nickname.setMaxLength(16);
        nickname.setValue(LocalIdentityModules.getNickname());
        nickname.setHint(Component.literal("Blank = account name"));
        addRenderableWidget(nickname);

        skinSource = new EditBox(this.font, left, 126, 300, 20, Component.literal("Skin source player"));
        skinSource.setMaxLength(16);
        skinSource.setValue(LocalIdentityModules.getSkinSource());
        skinSource.setHint(Component.literal("Username currently online"));
        addRenderableWidget(skinSource);

        addRenderableWidget(Button.builder(Component.literal("Save"), button -> save())
                .bounds(left, 174, 92, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Reset"), button -> {
            LocalIdentityModules.reset();
            nickname.setValue("");
            skinSource.setValue("");
            status = "Local name and skin override reset.";
        }).bounds(left + 102, 174, 92, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), button ->
                Minecraft.getInstance().setScreen(parent))
                .bounds(left + 208, 174, 92, 22).build());
    }

    private void save() {
        boolean nameOk = LocalIdentityModules.setNickname(nickname.getValue());
        boolean skinOk = LocalIdentityModules.setSkinSource(skinSource.getValue());
        if (!nameOk || !skinOk) {
            status = "Use 1-16 letters, numbers or underscores for each field.";
            return;
        }
        status = skinSource.getValue().isBlank()
                ? "Saved. The account skin is in use."
                : "Saved. The skin applies when that player is online in this world.";
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xE6101420);
        int left = this.width / 2 - 150;
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 26, 0xFFFFFFFF);
        graphics.drawString(this.font, "LOCAL DISPLAY NAME", left, 55, 0xFFB8C4D8);
        graphics.drawString(this.font, "SKIN SOURCE PLAYER", left, 109, 0xFFB8C4D8);
        graphics.drawString(this.font, "Both changes are visible only on your own client.", left, 208, 0xFF9AA6B8);
        graphics.drawString(this.font, "Skin source must be a player currently online in this world.", left, 224, 0xFF9AA6B8);
        if (!status.isBlank()) graphics.drawString(this.font, status, left, 250, 0xFFFFC66D);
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
