package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Read-only PvP status page and optional compact combat HUD. */
public final class AmethystFinderPvpToolkitScreen extends Screen {
    private static boolean hudEnabled;
    private static boolean showTargetDetails = true;

    public AmethystFinderPvpToolkitScreen() {
        super(Component.literal("PvP Toolkit"));
    }

    public static boolean isHudEnabled() {
        return hudEnabled;
    }

    public static boolean isShowTargetDetails() { return showTargetDetails; }
    public static void toggleTargetDetails() { showTargetDetails = !showTargetDetails; }

    public static void toggleHud() {
        hudEnabled = !hudEnabled;
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(
                Component.literal("Combat HUD: " + (hudEnabled ? "ON" : "OFF")),
                button -> {
                    hudEnabled = !hudEnabled;
                    Minecraft.getInstance().setScreen(new AmethystFinderPvpToolkitScreen());
                })
                .bounds(this.width / 2 - 115, this.height - 121, 230, 22).build());
        addRenderableWidget(Button.builder(
                Component.literal("Auto Totem: " + (AutoTotem.isEnabled() ? "ON" : "OFF")),
                button -> {
                    AutoTotem.setEnabled(!AutoTotem.isEnabled());
                    Minecraft.getInstance().setScreen(new AmethystFinderPvpToolkitScreen());
                })
                .bounds(this.width / 2 - 115, this.height - 93, 230, 22).build());
        addRenderableWidget(Button.builder(
                Component.literal("Totem threshold: " + AutoTotem.getThreshold() + " HP"),
                button -> {
                    AutoTotem.cycleThreshold();
                    Minecraft.getInstance().setScreen(new AmethystFinderPvpToolkitScreen());
                })
                .bounds(this.width / 2 - 115, this.height - 65, 230, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Back to main menu"),
                button -> Minecraft.getInstance().setScreen(new AmethystFinderMenuScreen()))
                .bounds(this.width / 2 - 115, this.height - 37, 230, 22).build());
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
            graphics.drawString(this.font,
                    "Auto Totem: " + (AutoTotem.isEnabled() ? "ON" : "OFF")
                            + "   Trigger at " + AutoTotem.getThreshold() + " HP",
                    left, y += line, AutoTotem.isEnabled() ? 0xFF55DD88 : 0xFFB8B8B8);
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
            graphics.drawCenteredString(this.font,
                    "Defensive helper only: Auto Totem moves an inventory totem to your offhand.",
                    this.width / 2, this.height - 148, 0xFF9DAABD);
        }
    }

    private static String itemName(ItemStack stack) {
        if (stack.isEmpty()) {
            return "Empty";
        }
        String name = stack.getHoverName().getString();
        return name.length() > 28 ? name.substring(0, 25) + "..." : name;
    }
}
