package dev.zackiboy.amethystfinder;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;

/**
 * Compact Shadow Client HUD. Status modules are laid out as horizontal pill groups
 * and wrap cleanly when the available screen width is limited.
 */
public final class ShadowHudRenderer {
    private static final int GROUP_HEIGHT = 22;
    private static final int ROW_GAP = 4;
    private static final int GROUP_GAP = 6;
    private static final int CHIP_GAP = 3;
    private static final int CORNER_RADIUS = 7;

    private record HudGroup(String title, int accent, List<String> chips) {}

    private ShadowHudRenderer() {}

    public static void render(GuiGraphics graphics, Minecraft client) {
        if (client.level == null || client.player == null || client.options.hideGui) {
            return;
        }

        AmethystFinderUiConfig.Theme theme = AmethystFinderUiConfig.theme();
        List<HudGroup> groups = new ArrayList<>();
        groups.add(new HudGroup("SHADOW", theme.accent(), List.of("CLIENT")));

        if (AmethystFinderPvpToolkitScreen.isHudEnabled()) {
            Player player = client.player;
            List<String> chips = new ArrayList<>();
            chips.add("HP " + Math.round(player.getHealth()));
            chips.add("ARMOR " + player.getArmorValue());
            int cooldown = Math.round(player.getAttackStrengthScale(0.0F) * 100.0F);
            chips.add("HIT " + cooldown + "%");
            if (client.crosshairPickEntity instanceof Player target && target != player) {
                String name = target.getName().getString();
                if (name.length() > 10) name = name.substring(0, 9) + "…";
                chips.add("TARGET " + name + " · " + Math.round(target.getHealth()) + "HP");
            }
            groups.add(new HudGroup("VITALS", 0xFFFF78A8, chips));
        }

        if (CombatAssistModules.isPlayerRadarEnabled()) {
            List<Player> nearby = CombatAssistModules.getNearbyPlayers(client);
            List<String> chips = new ArrayList<>();
            chips.add(nearby.size() + " nearby");
            int visible = Math.min(2, nearby.size());
            for (int i = 0; i < visible; i++) {
                Player other = nearby.get(i);
                String name = other.getName().getString();
                if (name.length() > 9) name = name.substring(0, 8) + "…";
                int distance = Math.round(client.player.distanceTo(other));
                chips.add(name + " " + CombatAssistModules.directionTo(client.player, other)
                        + " " + distance + "b");
            }
            if (nearby.size() > visible) chips.add("+" + (nearby.size() - visible));
            groups.add(new HudGroup("RADAR", 0xFF55D8FF, chips));
        }

        if (BaseFinderModules.isHudEnabled()) {
            List<String> chips = new ArrayList<>();
            chips.add(BaseFinderModules.getStorageCount() + " containers");
            chips.add(BaseFinderModules.getBaseClueCount() + " clues");
            BlockPos nearest = BaseFinderModules.getNearestStorage();
            if (nearest == null) {
                chips.add("No loaded result");
            } else {
                int distance = Math.round((float) Math.sqrt(client.player.blockPosition().distSqr(nearest)));
                chips.add("Nearest " + nearest.getX() + " " + nearest.getY() + " "
                        + nearest.getZ() + " · " + distance + "m");
            }
            groups.add(new HudGroup("STORAGE", 0xFF65E5A0, chips));
        }

        Font font = client.font;
        int screenWidth = client.getWindow().getGuiScaledWidth();
        int reservedRight = AmethystFinderUiConfig.isMinimapEnabled() ? 104 : 8;
        int maxRight = Math.max(120, screenWidth - reservedRight);
        int x = 8;
        int y = 8;

        for (HudGroup group : groups) {
            int width = measureGroup(font, group);
            if (x > 8 && x + width > maxRight) {
                x = 8;
                y += GROUP_HEIGHT + ROW_GAP;
            }
            drawGroup(graphics, font, theme, group, x, y, width);
            x += width + GROUP_GAP;
        }
    }

    private static int measureGroup(Font font, HudGroup group) {
        int labelWidth = font.width(group.title()) + 14;
        int width = 4 + labelWidth;
        if (!group.chips().isEmpty()) width += 4;
        for (String chip : group.chips()) {
            width += Math.max(24, font.width(chip) + 14) + CHIP_GAP;
        }
        return width + 2;
    }

    private static void drawGroup(GuiGraphics graphics, Font font,
                                  AmethystFinderUiConfig.Theme theme, HudGroup group,
                                  int left, int top, int width) {
        int bottom = top + GROUP_HEIGHT;
        fillRoundedRect(graphics, left + 1, top + 2, left + width + 1, bottom + 2,
                0x70000000, CORNER_RADIUS);
        fillRoundedRect(graphics, left, top, left + width, bottom, 0xFF465064, CORNER_RADIUS);
        fillRoundedRect(graphics, left + 1, top + 1, left + width - 1, bottom - 1,
                0xE9101420, CORNER_RADIUS - 1);

        int cursor = left + 4;
        int labelWidth = font.width(group.title()) + 14;
        fillRoundedRect(graphics, cursor, top + 3, cursor + labelWidth, bottom - 3,
                withAlpha(group.accent(), 238), 6);
        graphics.drawString(font, group.title(), cursor + 7,
                top + (GROUP_HEIGHT - font.lineHeight) / 2, 0xFF11131A, true);
        cursor += labelWidth + 4;

        for (String chip : group.chips()) {
            int chipWidth = Math.max(24, font.width(chip) + 14);
            fillRoundedRect(graphics, cursor, top + 3, cursor + chipWidth, bottom - 3,
                    0xFF293141, 6);
            graphics.drawString(font, chip, cursor + 7,
                    top + (GROUP_HEIGHT - font.lineHeight) / 2, theme.text(), true);
            cursor += chipWidth + CHIP_GAP;
        }
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    /** Rounded rectangle made from scanlines; avoids texture or custom-renderer dependencies. */
    public static void fillRoundedRect(GuiGraphics graphics, int left, int top,
                                       int right, int bottom, int color, int radius) {
        if (right <= left || bottom <= top) return;
        int r = Math.max(0, Math.min(radius, Math.min((right - left) / 2, (bottom - top) / 2)));
        if (r == 0) {
            graphics.fill(left, top, right, bottom, color);
            return;
        }
        graphics.fill(left, top + r, right, bottom - r, color);
        for (int row = 0; row < r; row++) {
            double offset = r - row - 0.5;
            int inset = (int) Math.ceil(r - Math.sqrt(r * r - offset * offset));
            graphics.fill(left + inset, top + row, right - inset, top + row + 1, color);
            graphics.fill(left + inset, bottom - row - 1, right - inset, bottom - row, color);
        }
    }
}
