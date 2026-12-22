package dev.zackiboy.amethystfinder;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

/** Draws surface markers for chunks where the client has detected a mature cluster. */
public final class AmethystFinderRenderer {
    private static final double MAX_MARKER_DISTANCE_SQUARED = 192.0 * 192.0;
    private static final int CIRCLE_SEGMENTS = 64;
    private static final float RADIUS = 7.35f;

    private AmethystFinderRenderer() {
    }

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(AmethystFinderRenderer::render);
    }

    private static void render(WorldRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null
                || client.level.dimension() != Level.OVERWORLD) {
            return;
        }

        Vec3 camera = client.gameRenderer.getMainCamera().position();
        PoseStack.Pose pose = context.matrices().last();
        MultiBufferSource consumers = context.consumers();
        if (consumers == null) {
            return;
        }

        VertexConsumer lines = consumers.getBuffer(RenderTypes.lines());
        Set<Long> renderedChunks = new HashSet<>();

        for (BlockPos cluster : AmethystChunkScanner.getFoundClusters()) {
            int chunkX = cluster.getX() >> 4;
            int chunkZ = cluster.getZ() >> 4;
            long key = (((long) chunkX) << 32) ^ (chunkZ & 0xffffffffL);
            if (!renderedChunks.add(key)) {
                continue;
            }

            int centerX = chunkX * 16 + 8;
            int centerZ = chunkZ * 16 + 8;
            if (camera.distanceToSqr(centerX, camera.y, centerZ) > MAX_MARKER_DISTANCE_SQUARED) {
                continue;
            }

            // Heightmap is read only for the chunk already represented by a detected cluster.
            int surfaceY = client.level.getHeight(Heightmap.Types.WORLD_SURFACE, centerX, centerZ);
            drawCircle(lines, pose, camera, centerX, surfaceY + 0.12, centerZ);
        }
    }

    private static void drawCircle(VertexConsumer lines, PoseStack.Pose pose, Vec3 camera,
                                   double centerX, double y, double centerZ) {
        for (int i = 0; i < CIRCLE_SEGMENTS; i++) {
            double a = (Math.PI * 2.0 * i) / CIRCLE_SEGMENTS;
            double b = (Math.PI * 2.0 * (i + 1)) / CIRCLE_SEGMENTS;

            float ax = (float) (centerX + Math.cos(a) * RADIUS - camera.x);
            float az = (float) (centerZ + Math.sin(a) * RADIUS - camera.z);
            float bx = (float) (centerX + Math.cos(b) * RADIUS - camera.x);
            float bz = (float) (centerZ + Math.sin(b) * RADIUS - camera.z);
            float relativeY = (float) (y - camera.y);

            lines.addVertex(pose, ax, relativeY, az).setColor(255, 85, 204, 230).setNormal(pose, 0.0f, 1.0f, 0.0f);
            lines.addVertex(pose, bx, relativeY, bz).setColor(255, 85, 204, 230).setNormal(pose, 0.0f, 1.0f, 0.0f);
        }
    }
}
