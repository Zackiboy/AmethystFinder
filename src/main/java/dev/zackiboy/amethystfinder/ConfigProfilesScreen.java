package dev.zackiboy.amethystfinder;

import java.io.IOException;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Saves and loads named Shadow Client configuration profiles. */
public final class ConfigProfilesScreen extends Screen {
    private final Screen parent;
    private EditBox profileName;
    private String profileNameValue = "default";
    private String status = "";
    private List<String> profiles = List.of();

    public ConfigProfilesScreen(Screen parent) {
        super(Component.literal("Shadow Client - Config Profiles"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 150;
        profileName = new EditBox(this.font, left, 66, 300, 20,
                Component.literal("Profile name"));
        profileName.setMaxLength(32);
        profileName.setValue(profileNameValue);
        profileName.setResponder(value -> profileNameValue = value);
        profileName.setHint(Component.literal("e.g. Survival, PvP, Building"));
        addRenderableWidget(profileName);

        addRenderableWidget(Button.builder(Component.literal("Save Profile"),
                button -> saveProfile()).bounds(left, 96, 144, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Load Profile"),
                button -> loadProfile(profileName.getValue())).bounds(left + 156, 96, 144, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Done"),
                button -> Minecraft.getInstance().setScreen(parent))
                .bounds(this.width / 2 - 46, this.height - 34, 92, 20).build());

        refreshProfiles();
        for (int i = 0; i < Math.min(8, profiles.size()); i++) {
            String name = profiles.get(i);
            int rowY = 140 + i * 24;
            addRenderableWidget(Button.builder(Component.literal("LOAD  " + name),
                    button -> loadProfile(name))
                    .bounds(left, rowY, 300, 20).build());
        }
    }

    private void saveProfile() {
        try {
            ConfigProfileManager.saveProfile(profileName.getValue(), Minecraft.getInstance());
            status = "Saved profile '" + profileName.getValue().trim() + "'.";
            refreshProfiles();
            rebuildWidgets();
        } catch (IOException exception) {
            status = exception.getMessage();
        }
    }

    private void loadProfile(String name) {
        try {
            ConfigProfileManager.LoadResult result =
                    ConfigProfileManager.loadProfile(name, Minecraft.getInstance());
            profileName.setValue(result.name());
            status = "Loaded " + result.name() + ": " + result.togglesChanged()
                    + " module toggles. Restart Minecraft to apply saved visual / scanner settings.";
            refreshProfiles();
            rebuildWidgets();
        } catch (IOException | NumberFormatException exception) {
            status = exception.getMessage() == null ? "Could not load profile." : exception.getMessage();
        }
    }

    private void refreshProfiles() {
        try {
            profiles = ConfigProfileManager.listProfiles();
        } catch (IOException exception) {
            profiles = List.of();
            status = "Could not list profiles: " + exception.getMessage();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xE60A0F17);
        int left = this.width / 2 - 150;
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 24, 0xFFFFFFFF);
        graphics.drawString(this.font, "PROFILE NAME", left, 52, 0xFFB8C4D8);
        graphics.drawString(this.font,
                "Saves module ON/OFF states and Shadow Client settings files.",
                left, 124, 0xFF9AA6B8);
        if (profiles.isEmpty()) {
            graphics.drawString(this.font, "No profiles saved yet.", left, 145, 0xFF9AA6B8);
        }
        if (!status.isBlank()) {
            graphics.drawString(this.font, status, left,
                    Math.max(174, this.height - 66), 0xFFFFC66D);
        }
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
    public boolean isPauseScreen() {
        return false;
    }
}
