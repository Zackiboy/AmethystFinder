package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Compact 15x15 minimap sampled only from chunks already loaded by the client. */
public final class AmethystFinderMinimap {
    private static final int RADIUS = 7;
    private static final int TILE = 5;

    private AmethystFinderMinimap() {}

    public static void render(GuiGraphics graphics, Minecraft client) {
        if (!AmethystFinderUiConfig.isMinimapEnabled() || client.level == null || client.player == null
                || client.options.hideGui) {
            return;
        }

        AmethystFinderUiConfig.Theme theme = AmethystFinderUiConfig.theme();
        int size = (RADIUS * 2 + 1) * TILE;
        int left = client.getWindow().getGuiScaledWidth() - size - 14;
        int top = 12;
        int playerX = client.player.blockPosition().getX();
        int playerY = client.player.blockPosition().getY();
        int playerZ = client.player.blockPosition().getZ();

        ShadowHudRenderer.fillRoundedRect(graphics,
                left - 6, top - 16, left + size + 6, top + size + 17, 0xFF394254, 8);
        ShadowHudRenderer.fillRoundedRect(graphics,
                left - 5, top - 15, left + size + 5, top + size + 16, 0xE810131C, 7);
        ShadowHudRenderer.fillRoundedRect(graphics,
                left - 1, top - 13, left + 28, top - 3, theme.accent(), 5);
        graphics.drawString(client.font, "MAP", left + 4, top - 12, 0xFF10131A, true);

        for (int dz = -RADIUS; dz <= RADIUS; dz++) {
            for (int dx = -RADIUS; dx <= RADIUS; dx++) {
                int worldX = playerX + dx;
                int worldZ = playerZ + dz;
                int x = left + (dx + RADIUS) * TILE;
                int y = top + (dz + RADIUS) * TILE;
                BlockPos probe = new BlockPos(worldX, playerY, worldZ);
                int color = 0xFF202A35;
                if (client.level.hasChunkAt(probe)) {
                    int surfaceY = client.level.getHeight(
                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, worldX, worldZ) - 1;
                    BlockPos surface = new BlockPos(worldX, surfaceY, worldZ);
                    BlockState state = client.level.getBlockState(surface);
                    if (state.getFluidState().isEmpty()) {
                        color = state.isAir() ? 0xFF26313B : (state.isSolid() ? 0xFF6B8065 : 0xFF8D826D);
                    } else {
                        color = 0xFF397DB5;
                    }
                }
                graphics.fill(x, y, x + TILE - 1, y + TILE - 1, color);
            }
        }

        int centerX = left + RADIUS * TILE;
        int centerY = top + RADIUS * TILE;
        graphics.fill(centerX - 2, centerY - 2, centerX + 3, centerY + 3, theme.accent());

        if (AmethystFinderUiConfig.isMinimapShowEntities()) {
            for (Player other : client.level.players()) {
                if (other == client.player || other.isSpectator()) continue;
                int dx = other.blockPosition().getX() - playerX;
                int dz = other.blockPosition().getZ() - playerZ;
                if (Math.abs(dx) <= RADIUS && Math.abs(dz) <= RADIUS) {
                    int dotX = left + (dx + RADIUS) * TILE;
                    int dotY = top + (dz + RADIUS) * TILE;
                    graphics.fill(dotX + 1, dotY + 1, dotX + 4, dotY + 4, 0xFFFF6464);
                }
            }
        }

        graphics.drawString(client.font, "N", left + size / 2 - 2, top + size + 3, theme.muted(), true);
    }
}
