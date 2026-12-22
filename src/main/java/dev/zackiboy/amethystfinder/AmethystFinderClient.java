package dev.zackiboy.amethystfinder;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;

/** Client entry point for AmethystFinder. */
public final class AmethystFinderClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientChunkEvents.CHUNK_LOAD.register((world, chunk) ->
                AmethystChunkScanner.onChunkLoaded(chunk));

        ClientChunkEvents.CHUNK_UNLOAD.register((world, chunk) ->
                AmethystChunkScanner.onChunkUnloaded(chunk));
    }
}
