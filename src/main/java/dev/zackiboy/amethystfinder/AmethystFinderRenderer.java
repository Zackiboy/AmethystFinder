package dev.zackiboy.amethystfinder;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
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
        if (client.level == null || client.player == null) {
            return;
        }

        Vec3 camera = client.gameRenderer.getMainCamera().position();
        PoseStack.Pose pose = context.matrices().last();
        MultiBufferSource consumers = context.consumers();
        if (consumers == null) {
            return;
        }

        VertexConsumer lines = consumers.getBuffer(RenderTypes.lines());
        VertexConsumer quads = consumers.getBuffer(RenderTypes.debugQuads());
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
            drawShadowMarker(lines, pose, camera, centerX, surfaceY + 0.12, centerZ,
                    AmethystFinderConfig.getMarkerRadius(), AmethystFinderConfig.getMarkerColor());
        }
        }

        drawSusChunkMarkers(client.level, lines, pose, camera);
        drawBlockHighlights(client.level, lines, quads, pose, camera, client.player.blockPosition());
        drawSoundMarkers(client.level, lines, pose, camera);
        drawPlayerHighlights(client, lines, quads, pose, camera);
        drawMobHighlights(client, lines, quads, context.matrices(), camera, context.commandQueue());
        drawWaypoint(lines, pose, camera);
    }

    private static void drawShadowMarker(VertexConsumer lines, PoseStack.Pose pose, Vec3 camera,
                                          double centerX, double y, double centerZ,
                                          float radius, int argb) {
        // Dark outer halo plus two coloured rings creates a shadowed surface marker.
        drawRing(lines, pose, camera, centerX, y - 0.025, centerZ,
                radius + 0.65f, 4, 5, 10, 210, CIRCLE_SEGMENTS);
        int red = (argb >> 16) & 0xFF;
        int green = (argb >> 8) & 0xFF;
        int blue = argb & 0xFF;
        drawRing(lines, pose, camera, centerX, y, centerZ, radius,
                red, green, blue, 245, CIRCLE_SEGMENTS);
        drawRing(lines, pose, camera, centerX, y + 0.015, centerZ, radius - 0.7f,
                red, green, blue, 120, CIRCLE_SEGMENTS);
    }

    private static void drawSusChunkMarkers(Level level, VertexConsumer lines,
                                             PoseStack.Pose pose, Vec3 camera) {
        if (!SusChunkFinderConfig.isEnabled()) return;
        for (SusChunkScanner.ChunkMarker marker : SusChunkScanner.getSuspiciousChunks()) {
            int centerX = marker.chunkX() * 16 + 8;
            int centerZ = marker.chunkZ() * 16 + 8;
            if (camera.distanceToSqr(centerX, camera.y, centerZ) > MAX_MARKER_DISTANCE_SQUARED) {
                continue;
            }
            BlockPos sample = new BlockPos(centerX, 0, centerZ);
            if (!level.hasChunkAt(sample)) continue;
            int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE, centerX, centerZ);
            drawShadowMarker(lines, pose, camera, centerX, surfaceY + 0.16, centerZ,
                    7.8f, SusChunkFinderConfig.getMarkerColor());
        }
    }

    private static void drawSoundMarkers(Level level, VertexConsumer lines,
                                         PoseStack.Pose pose, Vec3 camera) {
        final double maxDistance = SoundFinderConfig.getMaxRenderDistance();
        final double maxDistanceSquared = maxDistance * maxDistance;
        final Set<Long> renderedChunks = new HashSet<>();

        for (SoundFinderTracker.SoundMarker marker : SoundFinderTracker.getRecentMarkers()) {
            BlockPos source = marker.position();
            double sourceX = source.getX() + 0.5;
            double sourceY = source.getY() + 0.15;
            double sourceZ = source.getZ() + 0.5;
            if (camera.distanceToSqr(sourceX, sourceY, sourceZ) > maxDistanceSquared) {
                continue;
            }

            int chunkX = source.getX() >> 4;
            int chunkZ = source.getZ() >> 4;
            long chunkKey = (((long) chunkX) << 32) ^ (chunkZ & 0xffffffffL);
            if (!renderedChunks.add(chunkKey)) {
                continue;
            }

            // Only read the surface height when the source chunk is already loaded.
            if (level.hasChunkAt(source)) {
                int centerX = chunkX * 16 + 8;
                int centerZ = chunkZ * 16 + 8;
                int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE, centerX, centerZ);
                drawShadowMarker(lines, pose, camera, centerX, surfaceY + 0.14, centerZ,
                        6.8f, SoundFinderConfig.getMarkerColor());
            } else {
                // If the source chunk is no longer loaded, only draw at the sound's own position.
                int colour = SoundFinderConfig.getMarkerColor();
                drawRing(lines, pose, camera, sourceX, sourceY, sourceZ,
                        1.65f, (colour >> 16) & 0xFF, (colour >> 8) & 0xFF,
                        colour & 0xFF, 235, 28);
            }
        }
    }

    private static void drawRing(VertexConsumer lines, PoseStack.Pose pose, Vec3 camera,
                                 double centerX, double y, double centerZ, float radius,
                                 int red, int green, int blue, int alpha, int segments) {
        for (int i = 0; i < segments; i++) {
            double a = (Math.PI * 2.0 * i) / segments;
            double b = (Math.PI * 2.0 * (i + 1)) / segments;
            float ax = (float) (centerX + Math.cos(a) * radius - camera.x);
            float az = (float) (centerZ + Math.sin(a) * radius - camera.z);
            float bx = (float) (centerX + Math.cos(b) * radius - camera.x);
            float bz = (float) (centerZ + Math.sin(b) * radius - camera.z);
            float relativeY = (float) (y - camera.y);

            lines.addVertex(pose, ax, relativeY, az).setColor(red, green, blue, alpha)
                    .setNormal(pose, 0.0f, 1.0f, 0.0f).setLineWidth(1.0f);
            lines.addVertex(pose, bx, relativeY, bz).setColor(red, green, blue, alpha)
                    .setNormal(pose, 0.0f, 1.0f, 0.0f).setLineWidth(1.0f);
        }
    }

    private static void drawPlayerHighlights(Minecraft client, VertexConsumer lines,
                                              VertexConsumer quads, PoseStack.Pose pose, Vec3 camera) {
        boolean espEnabled = ReconModules.isPlayerEspEnabled();
        boolean tracersEnabled = ReconModules.isTracersEnabled();
        if (!espEnabled && !tracersEnabled) {
            return;
        }

        final double maxDistanceSquared = 160.0 * 160.0;
        final int maxRenderedPlayers = 64;
        int rendered = 0;
        int colour = ReconModules.getPlayerEspColour();
        int tracerColour = ReconModules.getTracerColour();
        boolean full = ReconModules.isPlayerEspFull();

        // Use the world's render snapshot rather than the mutable player list.
        for (Entity entity : client.level.entitiesForRendering()) {
            if (!(entity instanceof Player target)
                    || target == client.player || !target.isAlive()
                    || target.isRemoved() || target.isSpectator()) {
                continue;
            }

            AABB bounds = target.getBoundingBox();
            if (!isSafeEspBounds(bounds)) {
                continue;
            }
            Vec3 center = bounds.getCenter();
            if (camera.distanceToSqr(center) > maxDistanceSquared) {
                continue;
            }

            try {
                if (espEnabled) {
                    if (full) {
                        drawFilledBox(quads, pose, camera, bounds, colour);
                    }
                    drawEntityBox(lines, pose, camera, bounds,
                            (colour >> 16) & 0xFF, (colour >> 8) & 0xFF,
                            colour & 0xFF, (colour >>> 24) & 0xFF);
                }

                // Player Tracers is a separate module; it must work with Player ESP OFF.
                if (tracersEnabled) {
                    Vec3 end = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
                    drawWorldLine(lines, pose, camera, camera, end,
                            (tracerColour >> 16) & 0xFF, (tracerColour >> 8) & 0xFF,
                            tracerColour & 0xFF, (tracerColour >>> 24) & 0xFF);
                }
            } catch (RuntimeException exception) {
                // A malformed or transient entity should not take down the renderer.
                continue;
            }

            if (++rendered >= maxRenderedPlayers) {
                break;
            }
        }
    }

    private static boolean isSafeEspBounds(AABB bounds) {
        if (bounds == null) return false;

        double width = bounds.maxX - bounds.minX;
        double height = bounds.maxY - bounds.minY;
        double depth = bounds.maxZ - bounds.minZ;
        return Double.isFinite(bounds.minX) && Double.isFinite(bounds.minY)
                && Double.isFinite(bounds.minZ) && Double.isFinite(bounds.maxX)
                && Double.isFinite(bounds.maxY) && Double.isFinite(bounds.maxZ)
                && width > 0.0 && width <= 16.0
                && height > 0.0 && height <= 16.0
                && depth > 0.0 && depth <= 16.0;
    }

    private static void drawMobHighlights(Minecraft client, VertexConsumer lines,
                                            VertexConsumer quads, PoseStack matrices, Vec3 camera,
                                            SubmitNodeCollector commandQueue) {
        if (!ReconModules.isMobEspEnabled()) {
            return;
        }

        final int maxRenderedMobs = 128;
        int rendered = 0;
        int colour = ReconModules.getMobEspColour();
        int red = (colour >> 16) & 0xFF;
        int green = (colour >> 8) & 0xFF;
        int blue = colour & 0xFF;
        int alpha = (colour >>> 24) & 0xFF;

        for (Entity entity : client.level.entitiesForRendering()) {
            if (!(entity instanceof Mob mob) || !mob.isAlive() || mob.isRemoved()) {
                continue;
            }
            if (camera.distanceToSqr(mob.position()) > 160.0 * 160.0
                    || !MobEspConfig.isEnabled(mob.getType())) {
                continue;
            }

            AABB bounds = mob.getBoundingBox();
            if (!isSafeEspBounds(bounds)) {
                continue;
            }

            try {
                if (ReconModules.isMobEspFull()) {
                    drawFilledBox(quads, matrices.last(), camera, bounds, colour);
                }
                drawEntityBox(lines, matrices.last(), camera, bounds,
                        red, green, blue, alpha);
                if (ReconModules.areMobLabelsEnabled() && commandQueue != null) {
                    drawMobLabel(client, mob, matrices, camera, commandQueue, colour);
                }
            } catch (RuntimeException exception) {
                // Ignore a transient or malformed entity rather than crashing world rendering.
                continue;
            }

            if (++rendered >= maxRenderedMobs) {
                break;
            }
        }
    }

    /** Draws registry-path labels such as "pig" instead of translation keys or namespaces. */
    private static void drawMobLabel(Minecraft client, Mob mob, PoseStack matrices,
                                     Vec3 camera, SubmitNodeCollector commandQueue, int colour) {
        String name = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath()
                .replace('_', ' ').toLowerCase(Locale.ROOT);

        matrices.pushPose();
        try {
            matrices.translate(mob.getX() - camera.x,
                    mob.getY() + mob.getBbHeight() + 0.25 - camera.y,
                    mob.getZ() - camera.z);
            matrices.mulPose(client.gameRenderer.getMainCamera().rotation());
            matrices.scale(-0.025F, -0.025F, 0.025F);

            Font font = client.font;
            commandQueue.submitText(matrices, -font.width(name) / 2.0F, 0.0F,
                    Component.literal(name).getVisualOrderText(), true,
                    Font.DisplayMode.SEE_THROUGH, 15728880, colour, 0x50000000, 0);
        } finally {
            matrices.popPose();
        }
    }

    private static void drawWaypoint(VertexConsumer lines, PoseStack.Pose pose, Vec3 camera) {
        BlockPos waypoint = ReconModules.getWaypoint();
        if (waypoint == null) return;

        double x = waypoint.getX() + 0.5;
        double y = waypoint.getY() + 0.12;
        double z = waypoint.getZ() + 0.5;
        if (camera.distanceToSqr(x, y, z) <= 256.0 * 256.0) {
            drawRing(lines, pose, camera, x, y, z, 2.5f,
                    85, 245, 130, 235, 40);
        }
    }

    private static void drawEntityBox(VertexConsumer lines, PoseStack.Pose pose, Vec3 camera,
                                      AABB box, int red, int green, int blue, int alpha) {
        double[][] vertices = {
                {box.minX, box.minY, box.minZ}, {box.maxX, box.minY, box.minZ},
                {box.maxX, box.minY, box.maxZ}, {box.minX, box.minY, box.maxZ},
                {box.minX, box.maxY, box.minZ}, {box.maxX, box.maxY, box.minZ},
                {box.maxX, box.maxY, box.maxZ}, {box.minX, box.maxY, box.maxZ}
        };
        int[][] edges = {
                {0,1},{1,2},{2,3},{3,0},{4,5},{5,6},{6,7},{7,4},
                {0,4},{1,5},{2,6},{3,7}
        };
        for (int[] edge : edges) {
            double[] a = vertices[edge[0]];
            double[] b = vertices[edge[1]];
            drawWorldLine(lines, pose, camera,
                    new Vec3(a[0], a[1], a[2]), new Vec3(b[0], b[1], b[2]),
                    red, green, blue, alpha);
        }
    }

    private static void drawWorldLine(VertexConsumer lines, PoseStack.Pose pose, Vec3 camera,
                                      Vec3 from, Vec3 to, int red, int green, int blue, int alpha) {
        lines.addVertex(pose,
                (float) (from.x - camera.x), (float) (from.y - camera.y), (float) (from.z - camera.z))
                .setColor(red, green, blue, alpha).setNormal(pose, 0.0f, 1.0f, 0.0f).setLineWidth(1.0f);
        lines.addVertex(pose,
                (float) (to.x - camera.x), (float) (to.y - camera.y), (float) (to.z - camera.z))
                .setColor(red, green, blue, alpha).setNormal(pose, 0.0f, 1.0f, 0.0f).setLineWidth(1.0f);
    }

    private static void drawBlockHighlights(Level level, VertexConsumer lines, VertexConsumer quads,
                                             PoseStack.Pose pose, Vec3 camera, BlockPos playerPos) {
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

            if (BlockEspConfig.isFullMode()) {
                AABB box = new AABB(pos.getX(), pos.getY(), pos.getZ(),
                        pos.getX() + 1.0, pos.getY() + 1.0, pos.getZ() + 1.0);
                drawFilledBox(quads, pose, camera, box, highlight.argb());
                drawBlockBox(lines, pose, camera, pos, highlight.argb());
            } else {
                drawBlockBox(lines, pose, camera, pos, highlight.argb());
            }
            if (++rendered >= maxRenderedBlocks) {
                break;
            }
        }
    }

    private static void drawFilledBox(VertexConsumer quads, PoseStack.Pose pose, Vec3 camera,
                                       AABB box, int argb) {
        double[][] vertices = {
                {box.minX, box.minY, box.minZ}, {box.maxX, box.minY, box.minZ},
                {box.maxX, box.minY, box.maxZ}, {box.minX, box.minY, box.maxZ},
                {box.minX, box.maxY, box.minZ}, {box.maxX, box.maxY, box.minZ},
                {box.maxX, box.maxY, box.maxZ}, {box.minX, box.maxY, box.maxZ}
        };
        int[][] faces = {
                {0, 1, 2, 3}, {4, 7, 6, 5}, {0, 4, 5, 1},
                {1, 5, 6, 2}, {2, 6, 7, 3}, {3, 7, 4, 0}
        };
        int red = (argb >> 16) & 0xFF;
        int green = (argb >> 8) & 0xFF;
        int blue = argb & 0xFF;
        int alpha = Math.max(30, Math.min(96, ((argb >>> 24) & 0xFF) / 3));
        for (int[] face : faces) {
            for (int vertex : face) {
                double[] point = vertices[vertex];
                quads.addVertex(pose, (float) (point[0] - camera.x),
                        (float) (point[1] - camera.y), (float) (point[2] - camera.z))
                        .setColor(red, green, blue, alpha);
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
                    (int) blue, (int) alpha).setNormal(pose, 0.0f, 1.0f, 0.0f).setLineWidth(1.0f);
            lines.addVertex(pose, b[0], b[1], b[2]).setColor((int) red, (int) green,
                    (int) blue, (int) alpha).setNormal(pose, 0.0f, 1.0f, 0.0f).setLineWidth(1.0f);
        }
    }

}
