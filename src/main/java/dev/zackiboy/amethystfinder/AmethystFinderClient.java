package dev.zackiboy.amethystfinder;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;

import org.lwjgl.glfw.GLFW;

/** Client entry point for AmethystFinder. */
public final class AmethystFinderClient implements ClientModInitializer {
    private static Level lastLevel;

    @Override
    public void onInitializeClient() {
        AmethystFinderRenderer.register();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("amethystfinder", "general"));
        KeyMapping openBlockEsp = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.amethystfinder.open_block_esp",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_O,
                category
        ));

        ClientChunkEvents.CHUNK_LOAD.register((world, chunk) -> {
            // Chunk-load callbacks may arrive before END_CLIENT_TICK on the first world tick.
            // Reset here first so the just-loaded chunk is not discarded by the tick handler.
            handleWorldChange(world);

            if (world.dimension() == Level.OVERWORLD) {
                AmethystChunkScanner.onChunkLoaded(chunk);
                BlockEspScanner.onChunkLoaded(chunk);
            }
        });

        ClientChunkEvents.CHUNK_UNLOAD.register((world, chunk) -> {
            if (world.dimension() == Level.OVERWORLD) {
                AmethystChunkScanner.onChunkUnloaded(chunk);
                BlockEspScanner.onChunkUnloaded(chunk);
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            handleWorldChange(client.level);

            while (openBlockEsp.consumeClick()) {
                if (client.player != null && client.screen == null) {
                    client.setScreen(new BlockEspScreen());
                }
            }

            BlockEspScanner.tick();

            // The amethyst scanner processes at most one loaded chunk per tick
            // and handles its own periodic validation and full-area rescan.
            AmethystChunkScanner.refreshKnownClusters(client);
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

    private static void handleWorldChange(Level level) {
        if (lastLevel != level) {
            lastLevel = level;
            BlockEspScanner.clear();
            AmethystChunkScanner.clear();
            AmethystFinderRenderer.resetWorldState();
        }
    }
}
