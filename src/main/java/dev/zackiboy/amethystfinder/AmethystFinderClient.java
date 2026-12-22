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
            if (world.dimension() == Level.OVERWORLD) {
                AmethystChunkScanner.onChunkLoaded(chunk);
                BlockEspScanner.onChunkLoaded(chunk);
            }
        });

        ClientChunkEvents.CHUNK_UNLOAD.register((world, chunk) -> {
            AmethystChunkScanner.onChunkUnloaded(chunk);
            BlockEspScanner.onChunkUnloaded(chunk);
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level != lastLevel) {
                lastLevel = client.level;
                BlockEspScanner.clear();
                AmethystChunkScanner.clear();
                AmethystFinderRenderer.resetWorldState();
            }

            while (openBlockEsp.consumeClick()) {
                if (client.player != null && client.screen == null) {
                    client.setScreen(new BlockEspScreen());
                }
            }

            BlockEspScanner.tick();

            // Re-check previously discovered clusters so mined crystals disappear.
            // The amethyst scanner processes at most one loaded chunk per tick
            // and handles its own periodic mined-cluster validation.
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
}
