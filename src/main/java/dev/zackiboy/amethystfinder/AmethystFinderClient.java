package dev.zackiboy.amethystfinder;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import org.lwjgl.glfw.GLFW;

/** Client entry point for AmethystFinder. */
public final class AmethystFinderClient implements ClientModInitializer {
    private static Level lastLevel;

    @Override
    public void onInitializeClient() {
        AmethystFinderRenderer.register();
        // The sound manager is not ready during the Fabric client entrypoint.
        // Register the listener only after Minecraft has completed startup.
        ClientLifecycleEvents.CLIENT_STARTED.register(
                client -> client.getSoundManager().addListener(SoundFinderTracker::onSoundPlayed));

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("amethystfinder", "general"));
        KeyMapping openMenu = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.amethystfinder.open_menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, category));

        ClientChunkEvents.CHUNK_LOAD.register((world, chunk) -> {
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
            while (openMenu.consumeClick()) {
                if (client.player != null && client.screen == null) {
                    client.setScreen(new AmethystFinderMenuScreen());
                }
            }
            BlockEspScanner.tick();
            AmethystChunkScanner.refreshKnownClusters(client);
            SoundFinderTracker.getRecentMarkers();
            AutoTotem.tick(client);
            CombatModules.tick(client);
            AutoRefill.tick(client);
            AntiSpectatorMonitor.tick(client);
        });

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("amethystfinder", "hud"),
                (graphics, deltaTracker) -> {
                    Minecraft client = Minecraft.getInstance();
                    if (client.level != null && client.player != null) {
                        graphics.drawString(client.font, "Amethyst Finder", 8, 8, 0xFFFF55CC, true);
                    }
                });

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("amethystfinder", "pvp_hud"),
                (graphics, deltaTracker) -> {
                    Minecraft client = Minecraft.getInstance();
                    if (!AmethystFinderPvpToolkitScreen.isHudEnabled()
                            || client.level == null || client.player == null) {
                        return;
                    }
                    var player = client.player;
                    int cooldown = Math.round(player.getAttackStrengthScale(0.0F) * 100.0F);
                    graphics.fill(7, 26, 178, 66, 0xB9101726);
                    graphics.fill(7, 26, 178, 28, 0xFFFF70D2);
                    graphics.drawString(client.font,
                            "HP " + Math.round(player.getHealth() * 10.0F) / 10.0F
                                    + "   ARM " + player.getArmorValue(),
                            13, 34, 0xFFFFFFFF, true);
                    graphics.drawString(client.font, "Attack cooldown " + cooldown + "%",
                            13, 49, cooldown >= 100 ? 0xFF55DD88 : 0xFFFFFFFF, true);
                    if (client.crosshairPickEntity instanceof Player target && target != player) {
                        graphics.drawString(client.font,
                                target.getName().getString() + "  "
                                        + Math.round(target.getHealth() * 10.0F) / 10.0F + " HP",
                                13, 58, 0xFFFFD36B, true);
                    }
                });
    }

    private static void handleWorldChange(Level level) {
        if (lastLevel != level) {
            lastLevel = level;
            BlockEspScanner.clear();
            AmethystChunkScanner.clear();
            SoundFinderTracker.clear();
            CombatModules.clearWorldState();
            AntiSpectatorMonitor.clearWorldState();
            AmethystFinderRenderer.resetWorldState();
        }
    }
}
