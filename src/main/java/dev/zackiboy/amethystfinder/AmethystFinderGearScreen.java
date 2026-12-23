package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Read-only equipment durability overview. */
public final class AmethystFinderGearScreen extends Screen {
    public AmethystFinderGearScreen() {
        super(Component.literal("Gear Durability Monitor"));
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Back to main menu"),
                button -> Minecraft.getInstance().setScreen(new AmethystFinderMenuScreen()))
                .bounds(this.width / 2 - 110, this.height - 34, 220, 22).build());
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
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 24, 0xFFFF55CC);

        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            graphics.drawCenteredString(this.font, "Join a world to inspect your equipment.",
                    this.width / 2, this.height / 2, 0xFFFFFFFF);
        } else {
            int left = this.width / 2 - 190;
            int y = 70;
            int spacing = 30;

            drawStack(graphics, left, y, "Main hand", client.player.getMainHandItem());
            drawStack(graphics, left, y += spacing, "Off hand", client.player.getOffhandItem());
            drawStack(graphics, left, y += spacing, "Head", client.player.getItemBySlot(EquipmentSlot.HEAD));
            drawStack(graphics, left, y += spacing, "Chest", client.player.getItemBySlot(EquipmentSlot.CHEST));
            drawStack(graphics, left, y += spacing, "Legs", client.player.getItemBySlot(EquipmentSlot.LEGS));
            drawStack(graphics, left, y += spacing, "Feet", client.player.getItemBySlot(EquipmentSlot.FEET));

            graphics.drawCenteredString(this.font,
                    "Items below 15% durability are highlighted in red.",
                    this.width / 2, this.height - 54, 0xFFB8B8B8);
        }
    }

    private void drawStack(GuiGraphics graphics, int x, int y, String label, ItemStack stack) {
        if (stack.isEmpty()) {
            graphics.drawString(this.font, label + ": Empty", x, y, 0xFF888888);
            return;
        }

        String name = stack.getHoverName().getString();
        if (name.length() > 34) {
            name = name.substring(0, 31) + "...";
        }

        if (!stack.isDamageableItem() || stack.getMaxDamage() <= 0) {
            graphics.drawString(this.font, label + ": " + name + " (no durability)",
                    x, y, 0xFFB8B8B8);
            return;
        }

        int maximum = stack.getMaxDamage();
        int remaining = Math.max(0, maximum - stack.getDamageValue());
        int percent = Math.round(remaining * 100.0f / maximum);
        int color = percent <= 15 ? 0xFFFF5555 : 0xFF55DD88;
        graphics.drawString(this.font,
                label + ": " + name + "  " + remaining + "/" + maximum + " (" + percent + "%)",
                x, y, color);
    }
}
