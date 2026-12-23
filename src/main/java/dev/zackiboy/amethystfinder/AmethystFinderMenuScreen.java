package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Two-column launcher for all AmethystFinder modules. */
public final class AmethystFinderMenuScreen extends Screen {
    private final Screen parent;

    public AmethystFinderMenuScreen() {
        this(null);
    }

    public AmethystFinderMenuScreen(Screen parent) {
        super(Component.literal("AmethystFinder"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int gap = 10;
        int buttonWidth = Math.min(190, (this.width - 54 - gap) / 2);
        int totalWidth = buttonWidth * 2 + gap;
        int left = this.width / 2 - totalWidth / 2;
        int right = left + buttonWidth + gap;
        int top = Math.max(68, (this.height - 196) / 2);
        int step = 32;

        addModuleButton("Amethyst Finder", left, top, buttonWidth,
                () -> Minecraft.getInstance().setScreen(new AmethystFinderSettingsScreen()));
        addModuleButton("Block ESP", right, top, buttonWidth,
                () -> Minecraft.getInstance().setScreen(new BlockEspScreen()));
        addModuleButton("Sound Finder", left, top + step, buttonWidth,
                () -> Minecraft.getInstance().setScreen(new SoundFinderScreen()));
        addModuleButton("World Inspector", right, top + step, buttonWidth,
                () -> Minecraft.getInstance().setScreen(new AmethystFinderWorldInspectorScreen()));
        addModuleButton("Gear Monitor", left, top + step * 2, buttonWidth,
                () -> Minecraft.getInstance().setScreen(new AmethystFinderGearScreen()));
        addModuleButton("PvP Toolkit", right, top + step * 2, buttonWidth,
                () -> Minecraft.getInstance().setScreen(new AmethystFinderPvpToolkitScreen()));
        addModuleButton("Spectator Watch", left, top + step * 3, buttonWidth,
                () -> Minecraft.getInstance().setScreen(new AmethystFinderSpectatorWatchScreen()));
        addModuleButton("Help and Controls", right, top + step * 3, buttonWidth,
                () -> Minecraft.getInstance().setScreen(new AmethystFinderHelpScreen()));
        addModuleButton("PvP Utilities", left, top + step * 4, buttonWidth,
                () -> Minecraft.getInstance().setScreen(new AmethystFinderCombatModulesScreen()));

        addRenderableWidget(Button.builder(Component.literal("Close"),
                button -> Minecraft.getInstance().setScreen(parent))
                .bounds(this.width / 2 - 90, this.height - 31, 180, 20).build());
    }

    private void addModuleButton(String label, int x, int y, int width, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), button -> action.run())
                .bounds(x, y, width, 26).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int panelLeft = this.width / 2 - 215;
        int panelRight = this.width / 2 + 215;
        int panelTop = 58;
        int panelBottom = this.height - 39;
        graphics.fill(panelLeft, panelTop, panelRight, panelBottom, 0x55111726);
        graphics.fill(panelLeft, panelTop, panelRight, panelTop + 2, 0xFFFF55CC);
        graphics.drawCenteredString(this.font, "AMETHYST FINDER", this.width / 2, 20, 0xFFFF70D2);
        graphics.drawCenteredString(this.font,
                "CLIENT TOOLKIT  /  SCANNERS  /  COMBAT  /  WORLD INFO",
                this.width / 2, 39, 0xFFB9C6D8);
        graphics.drawCenteredString(this.font,
                "Amethyst: " + (AmethystFinderConfig.isEnabled() ? "ON" : "OFF")
                        + "    Sound filters: " + SoundFinderConfig.getEnabledCount(),
                this.width / 2, this.height - 63, 0xFFD5DCE8);
        graphics.drawCenteredString(this.font,
                "PvP HUD: " + (AmethystFinderPvpToolkitScreen.isHudEnabled() ? "ON" : "OFF")
                        + "    Auto Totem: " + (AutoTotem.isEnabled() ? "ON" : "OFF"),
                this.width / 2, this.height - 50, 0xFFD5DCE8);
    }
}
