package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** PvP status page with a defensive Auto Totem option and compact status HUD. */
public final class AmethystFinderPvpToolkitScreen extends Screen {
    private static boolean hudEnabled;

    public AmethystFinderPvpToolkitScreen() {
        super(Component.literal("PvP Toolkit"));
    }

    public static boolean isHudEnabled() {
        return hudEnabled;
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(
                Component.literal("Auto Totem: "
                        + (AmethystFinderConfig.isAutoTotemEnabled() ? "ON" : "OFF")),
                button -> {
                    AmethystFinderConfig.setAutoTotemEnabled(
                            !AmethystFinderConfig.isAutoTotemEnabled());
                    Minecraft.getInstance().setScreen(new AmethystFinderPvpToolkitScreen());
                })
                .bounds(this.width / 2 - 115, this.height - 120, 230, 20).build());

        addRenderableWidget(Button.builder(
                Component.literal("Auto Totem delay: "
                        + AmethystFinderConfig.getAutoTotemDelayTicks() + " ticks (click to cycle)"),
                button -> {
                    int nextDelay = (AmethystFinderConfig.getAutoTotemDelayTicks() + 1) % 11;
                    AmethystFinderConfig.setAutoTotemDelayTicks(nextDelay);
                    Minecraft.getInstance().setScreen(new AmethystFinderPvpToolkitScreen());
                })
                .bounds(this.width / 2 - 115, this.height - 94, 230, 20).build());

        addRenderableWidget(Button.builder(
                Component.literal("Combat HUD: " + (hudEnabled ? "ON" : "OFF")),
                button -> {
                    hudEnabled = !hudEnabled;
                    Minecraft.getInstance().setScreen(new AmethystFinderPvpToolkitScreen());
                })
                .bounds(this.width / 2 - 115, this.height - 68, 230, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Back to main menu"),
                button -> Minecraft.getInstance().setScreen(new AmethystFinderMenuScreen()))
                .bounds(this.width / 2 - 115, this.height - 42, 230, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xE6101726);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 24, 0xFFFF70D2);
        graphics.drawCenteredString(this.font,
                "Auto Totem replaces a consumed offhand totem from your inventory.",
                this.width / 2, this.height - 136, 0xFFB8D7FF);

        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            graphics.drawCenteredString(this.font, "Join a world to view combat information.",
                    this.width / 2, this.height / 2, 0xFFFFFFFF);
        } else {
            var player = client.player;
            int left = this.width / 2 - 190;
            int y = 66;
            int line = 23;
            graphics.drawString(this.font,
                    String.format(java.util.Locale.ROOT, "Health: %.1f / %.1f",
                            player.getHealth(), player.getMaxHealth()),
                    left, y, 0xFFFF7777);
            graphics.drawString(this.font, "Absorption: "
                    + String.format(java.util.Locale.ROOT, "%.1f", player.getAbsorptionAmount()),
                    left + 205, y, 0xFFFFD36B);
            graphics.drawString(this.font, "Armour points: " + player.getArmorValue(),
                    left, y += line, 0xFFB8D7FF);
            graphics.drawString(this.font, "Hunger: " + player.getFoodData().getFoodLevel(),
                    left + 205, y, 0xFFFFD36B);
            int cooldown = Math.round(player.getAttackStrengthScale(0.0F) * 100.0F);
            graphics.drawString(this.font, "Attack cooldown: " + cooldown + "%",
                    left, y += line, cooldown >= 100 ? 0xFF55DD88 : 0xFFFFFFFF);
            graphics.drawString(this.font, "Active effects: " + player.getActiveEffects().size(),
                    left + 205, y, 0xFFB8D7FF);
            graphics.drawString(this.font, "Main hand: " + itemName(player.getMainHandItem()),
                    left, y += line, 0xFFFFFFFF);
            graphics.drawString(this.font, "Off hand: " + itemName(player.getOffhandItem()),
                    left, y += line, 0xFFFFFFFF);
            graphics.fill(left, y + 25, this.width / 2 + 190, y + 26, 0xFF39465B);
            graphics.drawString(this.font, "CROSSHAIR TARGET", left, y += 39, 0xFFFF70D2);
            if (client.crosshairPickEntity instanceof Player target && target != player) {
                int distance = Math.round(player.distanceTo(target));
                graphics.drawString(this.font, "Player: " + target.getName().getString(),
                        left, y += line, 0xFFFFFFFF);
                graphics.drawString(this.font, String.format(java.util.Locale.ROOT,
                        "Health: %.1f / %.1f    Distance: %d blocks",
                        target.getHealth(), target.getMaxHealth(), distance),
                        left, y += line, 0xFFFFFFFF);
            } else {
                graphics.drawString(this.font, "No player currently under your crosshair.",
                        left, y += line, 0xFFB8B8B8);
            }
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private static String itemName(ItemStack stack) {
        if (stack.isEmpty()) {
            return "Empty";
        }
        String name = stack.getHoverName().getString();
        return name.length() > 28 ? name.substring(0, 25) + "..." : name;
    }
}
