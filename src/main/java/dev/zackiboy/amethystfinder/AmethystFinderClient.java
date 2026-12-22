package dev.zackiboy.amethystfinder;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;

/** Client entry point for AmethystFinder. */
public final class AmethystFinderClient implements ClientModInitializer {
    private static int refreshTicks;

    @Override
    public void onInitializeClient() {
        AmethystFinderRenderer.register();

        ClientChunkEvents.CHUNK_LOAD.register((world, chunk) -> {
            if (world.dimension() == Level.OVERWORLD) {
                AmethystChunkScanner.onChunkLoaded(chunk);
            }
        });

        ClientChunkEvents.CHUNK_UNLOAD.register((world, chunk) ->
                AmethystChunkScanner.onChunkUnloaded(chunk));

        // Re-check nearby chunks periodically so mined clusters disappear from the cache.
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (++refreshTicks >= 40) {
                refreshTicks = 0;
                AmethystChunkScanner.refreshKnownClusters(client);
            }
        });

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("amethystfinder", "hud"),
                (graphics, deltaTracker) -> {
                    Minecraft client = Minecraft.getInstance();
                    if (client.level != null && client.player != null) {
                        graphics.drawString(client.font, "Amethyst Finder", 8, 8, 0xFFFF55CC, true);
                    }
                }
        );
    }
}
