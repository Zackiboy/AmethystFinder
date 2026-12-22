package dev.zackiboy.amethystfinder;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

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
    private static final Set<Long> DUG_CHUNKS = ConcurrentHashMap.newKeySet();

    private AmethystFinderRenderer() {
    }

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(AmethystFinderRenderer::render);
    }

    /** Clears per-world exploration state when the client changes worlds. */
    public static void resetWorldState() {
        DUG_CHUNKS.clear();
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

        if (AmethystFinderConfig.areMarkersVisible()) {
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

            // Permanently hide this session's surface marker once the player digs below Y=-1
            // inside that marked chunk.
            BlockPos playerPos = client.player.blockPosition();
            if (playerPos.getY() < -1
                    && (playerPos.getX() >> 4) == chunkX
                    && (playerPos.getZ() >> 4) == chunkZ) {
                DUG_CHUNKS.add(key);
            }
            if (DUG_CHUNKS.contains(key)) {
                continue;
            }

            // Heightmap is read only for the chunk already represented by a detected cluster.
            int surfaceY = client.level.getHeight(Heightmap.Types.WORLD_SURFACE, centerX, centerZ);
            drawCircle(lines, pose, camera, centerX, surfaceY + 0.12, centerZ);
        }
        }

        drawBlockHighlights(client.level, lines, pose, camera, client.player.blockPosition());
        drawSoundMarkers(lines, pose, camera);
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

    private static void drawSoundMarkers(VertexConsumer lines, PoseStack.Pose pose, Vec3 camera) {
        final int segments = 28;
        final float radius = 1.65f;
        final double maxDistanceSquared = 128.0 * 128.0;

        for (SoundFinderTracker.SoundMarker marker : SoundFinderTracker.getRecentMarkers()) {
            BlockPos source = marker.position();
            double centerX = source.getX() + 0.5;
            double centerY = source.getY() + 0.15;
            double centerZ = source.getZ() + 0.5;
            if (camera.distanceToSqr(centerX, centerY, centerZ) > maxDistanceSquared) {
                continue;
            }

            for (int i = 0; i < segments; i++) {
                double a = (Math.PI * 2.0 * i) / segments;
                double b = (Math.PI * 2.0 * (i + 1)) / segments;
                float ax = (float) (centerX + Math.cos(a) * radius - camera.x);
                float az = (float) (centerZ + Math.sin(a) * radius - camera.z);
                float bx = (float) (centerX + Math.cos(b) * radius - camera.x);
                float bz = (float) (centerZ + Math.sin(b) * radius - camera.z);
                float y = (float) (centerY - camera.y);

                lines.addVertex(pose, ax, y, az).setColor(60, 220, 255, 235)
                        .setNormal(pose, 0.0f, 1.0f, 0.0f);
                lines.addVertex(pose, bx, y, bz).setColor(60, 220, 255, 235)
                        .setNormal(pose, 0.0f, 1.0f, 0.0f);
            }
        }
    }

    private static void drawBlockHighlights(Level level, VertexConsumer lines, PoseStack.Pose pose,
                                             Vec3 camera, BlockPos playerPos) {
        final double maxDistanceSquared = 112.0 * 112.0;
        final int maxRenderedBlocks = 1200;
        int rendered = 0;

        int centerChunkX = playerPos.getX() >> 4;
        int centerChunkZ = playerPos.getZ() >> 4;
        for (BlockEspScanner.Highlight highlight
                : BlockEspScanner.getHighlightsNear(centerChunkX, centerChunkZ, 8)) {
            BlockPos pos = highlight.position();
            // Ignore stale cached entries immediately when a block is mined or replaced.
            if (level.getBlockState(pos).getBlock() != highlight.block()) {
                continue;
            }

            double centerX = pos.getX() + 0.5;
            double centerY = pos.getY() + 0.5;
            double centerZ = pos.getZ() + 0.5;
            if (camera.distanceToSqr(centerX, centerY, centerZ) > maxDistanceSquared) {
                continue;
            }

            drawBlockBox(lines, pose, camera, pos, highlight.argb());
            if (++rendered >= maxRenderedBlocks) {
                break;
            }
        }
    }

    private static void drawBlockBox(VertexConsumer lines, PoseStack.Pose pose, Vec3 camera,
                                     BlockPos pos, int argb) {
        float x0 = (float) (pos.getX() - camera.x);
        float y0 = (float) (pos.getY() - camera.y);
        float z0 = (float) (pos.getZ() - camera.z);
        float x1 = x0 + 1.0f;
        float y1 = y0 + 1.0f;
        float z1 = z0 + 1.0f;

        float red = (argb >> 16) & 0xFF;
        float green = (argb >> 8) & 0xFF;
        float blue = argb & 0xFF;
        float alpha = (argb >>> 24) & 0xFF;

        float[][] vertices = {
                {x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1},
                {x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}
        };
        int[][] edges = {
                {0, 1}, {1, 2}, {2, 3}, {3, 0},
                {4, 5}, {5, 6}, {6, 7}, {7, 4},
                {0, 4}, {1, 5}, {2, 6}, {3, 7}
        };

        for (int[] edge : edges) {
            float[] a = vertices[edge[0]];
            float[] b = vertices[edge[1]];
            lines.addVertex(pose, a[0], a[1], a[2]).setColor((int) red, (int) green,
                    (int) blue, (int) alpha).setNormal(pose, 0.0f, 1.0f, 0.0f);
            lines.addVertex(pose, b[0], b[1], b[2]).setColor((int) red, (int) green,
                    (int) blue, (int) alpha).setNormal(pose, 0.0f, 1.0f, 0.0f);
        }
    }

}
