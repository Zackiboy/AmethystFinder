package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.network.chat.Component;

/** Live read-only information about the player's current world position. */
public final class AmethystFinderWorldInspectorScreen extends Screen {
    public AmethystFinderWorldInspectorScreen() {
        super(Component.literal("World Inspector"));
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
        if (client.level == null || client.player == null) {
            graphics.drawCenteredString(this.font, "Join a world to inspect live world information.",
                    this.width / 2, this.height / 2, 0xFFFFFFFF);
        } else {
            BlockPos position = client.player.blockPosition();
            ChunkPos chunk = new ChunkPos(position);
            String biome = client.level.getBiome(position).unwrapKey()
                    .map(key -> key.identifier().toString())
                    .orElse("Unknown");
            int blockLight = client.level.getBrightness(LightLayer.BLOCK, position);
            int skyLight = client.level.getBrightness(LightLayer.SKY, position);

            int left = this.width / 2 - 170;
            int y = 66;
            int line = 25;
            graphics.drawString(this.font, "Dimension: " + client.level.dimension().identifier(),
                    left, y, 0xFFFFFFFF);
            graphics.drawString(this.font, String.format(java.util.Locale.ROOT,
                    "Position: X %.2f   Y %.2f   Z %.2f",
                    client.player.getX(), client.player.getY(), client.player.getZ()),
                    left, y += line, 0xFFFFFFFF);
            graphics.drawString(this.font, "Block: " + position.getX() + ", "
                    + position.getY() + ", " + position.getZ(), left, y += line, 0xFFFFFFFF);
            graphics.drawString(this.font, "Chunk: " + chunk.x + ", " + chunk.z,
                    left, y += line, 0xFFFFFFFF);
            graphics.drawString(this.font, "Facing: " + client.player.getDirection().getName(),
                    left, y += line, 0xFFFFFFFF);
            graphics.drawString(this.font, "Biome: " + biome, left, y += line, 0xFFFFFFFF);
            graphics.drawString(this.font, "Light level: block " + blockLight
                    + " / sky " + skyLight, left, y += line, 0xFF80DFFF);

            graphics.drawCenteredString(this.font, "Live values update while this screen is open.",
                    this.width / 2, this.height - 54, 0xFFB8B8B8);
        }
    }
}
