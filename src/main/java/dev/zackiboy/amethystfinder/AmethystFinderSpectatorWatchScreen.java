package dev.zackiboy.amethystfinder;

import java.util.Comparator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * Reports only spectator player entities already tracked by this client nearby.
 * It does not query server-only data, request chunks, or reveal untracked players.
 */
public final class AmethystFinderSpectatorWatchScreen extends Screen {
    public AmethystFinderSpectatorWatchScreen() {
        super(Component.literal("Spectator Watch"));
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(
                Component.literal("Spectator alerts: " + (AntiSpectatorMonitor.areAlertsEnabled() ? "ON" : "OFF")),
                button -> {
                    AntiSpectatorMonitor.toggleAlerts();
                    Minecraft.getInstance().setScreen(new AmethystFinderSpectatorWatchScreen());
                }).bounds(this.width / 2 - 115, this.height - 91, 230, 22).build());
        addRenderableWidget(Button.builder(
                Component.literal("Detection radius: " + AntiSpectatorMonitor.getRadius() + " blocks"),
                button -> {
                    AntiSpectatorMonitor.cycleRadius();
                    Minecraft.getInstance().setScreen(new AmethystFinderSpectatorWatchScreen());
                }).bounds(this.width / 2 - 115, this.height - 63, 230, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Back to main menu"),
                button -> Minecraft.getInstance().setScreen(new AmethystFinderMenuScreen()))
                .bounds(this.width / 2 - 115, this.height - 35, 230, 22).build());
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
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 24, 0xFFFF70D2);
        graphics.drawCenteredString(this.font, "Nearby spectator entities already tracked by your client",
                this.width / 2, 44, 0xFFB9C6D8);
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null) {
            graphics.drawCenteredString(this.font, "Join a world to check client-tracked players.",
                    this.width / 2, this.height / 2, 0xFFFFFFFF);
        } else {
            List<? extends Player> nearby = client.level.players().stream()
                    .filter(other -> other != client.player)
                    .filter(Player::isSpectator)
                    .filter(other -> other.distanceToSqr(client.player) <= (double) AntiSpectatorMonitor.getRadius() * AntiSpectatorMonitor.getRadius())
                    .sorted(Comparator.comparingDouble(other ->
                            other.distanceToSqr(client.player)))
                    .toList();
            int left = this.width / 2 - 190;
            int y = 76;
            if (nearby.isEmpty()) {
                graphics.drawString(this.font,
                        "No client-tracked spectator players detected within " + AntiSpectatorMonitor.getRadius() + " blocks.",
                        left, y, 0xFF8BE0A4);
            } else {
                graphics.drawString(this.font,
                        "Detected " + nearby.size() + " nearby spectator player(s):",
                        left, y, 0xFFFF7777);
                y += 28;
                for (Player spectator : nearby) {
                    if (y > this.height - 92) {
                        break;
                    }
                    int distance = Math.round(client.player.distanceTo(spectator));
                    graphics.drawString(this.font,
                            spectator.getName().getString() + "  -  " + distance + " blocks",
                            left, y, 0xFFFFFFFF);
                    y += 25;
                }
            }
        }
        graphics.fill(26, this.height - 116, this.width - 26, this.height - 115, 0xFF39465B);
        graphics.drawCenteredString(this.font,
                "Alerts: " + (AntiSpectatorMonitor.areAlertsEnabled() ? "ON" : "OFF") + "   /   Radius: " + AntiSpectatorMonitor.getRadius() + " blocks",
                this.width / 2, this.height - 110, 0xFFFFD36B);
        graphics.drawCenteredString(this.font,
                "Only already tracked entities can be reported; hidden server-side spectators cannot be exposed.",
                this.width / 2, this.height - 98, 0xFF9DAABD);
    }
}
