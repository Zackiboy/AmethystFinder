package dev.zackiboy.amethystfinder;

import java.util.List;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Client entry point for AmethystFinder. */
public final class AmethystFinderClient implements ClientModInitializer {
    private static Level lastLevel;

    @Override
    public void onInitializeClient() {
        AmethystFinderRenderer.register();
        // The sound manager is not ready during the Fabric client entrypoint.
        // Register the listener only after Minecraft has completed startup.
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            client.getSoundManager().addListener(SoundFinderTracker::onSoundPlayed);
            // Minecraft has now loaded options.txt; clear old module bindings exactly once.
            AmethystFinderKeybinds.resetSavedModuleBindingsOnce(client);
        });

        AmethystFinderKeybinds.register();

        ClientChunkEvents.CHUNK_LOAD.register((world, chunk) -> {
            handleWorldChange(world);
            SusChunkScanner.onChunkLoaded(chunk);
            // Block ESP powers Light Finder, storage/base ESP and block highlights
            // in every dimension. Amethyst cluster scanning remains Overworld-only.
            BlockEspScanner.onChunkLoaded(chunk);
            if (world.dimension() == Level.OVERWORLD) {
                AmethystChunkScanner.onChunkLoaded(chunk);
            }
        });
        ClientChunkEvents.CHUNK_UNLOAD.register((world, chunk) -> {
            SusChunkScanner.onChunkUnloaded(chunk);
            BlockEspScanner.onChunkUnloaded(chunk);
            if (world.dimension() == Level.OVERWORLD) {
                AmethystChunkScanner.onChunkUnloaded(chunk);
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            handleWorldChange(client.level);
            while (AmethystFinderKeybinds.consumeOpenMenu()) {
                if (client.player != null && client.screen == null) {
                    client.setScreen(new AmethystFinderHudLayoutScreen());
                }
            }
            while (AmethystFinderKeybinds.consumeMinimap()) {
                AmethystFinderUiConfig.toggleMinimap();
            }
            while (AmethystFinderKeybinds.consumeCombatHud()) {
                AmethystFinderPvpToolkitScreen.toggleHud();
            }
            while (AmethystFinderKeybinds.consumeCombatMaster()) {
                CombatMasterSwitch.toggle(client);
            }
            while (AmethystFinderKeybinds.consumePearl()) {
                UtilityAutomationModules.usePearl(client);
            }
            while (AmethystFinderKeybinds.consumeElytraSwap()) {
                MovementSwapModules.toggleElytraChestplate(client);
            }
            while (AmethystFinderKeybinds.consumeFreecam()) {
                FreecamModules.toggle(client);
            }
            AmethystFinderKeybinds.processModuleToggles(client);
            AutoRelogModules.tick(client);
            BlockEspScanner.tick();
            SusChunkScanner.tick(client);
            BaseFinderModules.tick(client);
            AmethystChunkScanner.refreshKnownClusters(client);
            SoundFinderTracker.getRecentMarkers();
            if (CombatMasterSwitch.isEnabled()) {
                AutoTotem.tick(client);
                AutoAnchorMacro.tick(client);
                AutoCrystalModules.tick(client);
                AutoShieldBreaker.tick(client);
                CombatModules.tick(client);
            }
            TargetHunterModules.tick(client);
            // Auto Sprint lives in Misc, so keep its tick active while Combat is paused.
            CombatAssistModules.tick(client);
            UtilityAutomationModules.tick(client);
            ServerAutomationModules.tick(client);
            FreecamModules.tick(client);
            FlyModules.tick(client);
            BoatFlyModules.tick(client);
            if (CombatMasterSwitch.isEnabled()) {
                AutoRefill.tick(client);
                AntiSpectatorMonitor.tick(client);
            }
            ClientExtrasModules.tick(client);
            MacroModule.tick(client);
        });

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("amethystfinder", "hud"),
                (graphics, deltaTracker) -> {
                    Minecraft client = Minecraft.getInstance();
                    if (client.level != null && client.player != null && !client.options.hideGui) {
                        AmethystFinderMinimap.render(graphics, client);
                        ClientExtrasModules.renderHud(graphics, client);
                        TargetHunterModules.renderHud(graphics, client);
                    }
                });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            ClientExtrasModules.restoreZoom(client);
            FullbrightModules.disable(client);
            FlyModules.disable(client);
            BoatFlyModules.disable();
        });
    }

    private static void handleWorldChange(Level level) {
        if (lastLevel != level) {
            lastLevel = level;
            BlockEspScanner.clear();
            AmethystChunkScanner.clear();
            SusChunkScanner.clear();
            SoundFinderTracker.clear();
            CombatModules.clearWorldState();
            AntiSpectatorMonitor.clearWorldState();
            AmethystFinderRenderer.resetWorldState();
            AutoAnchorMacro.clearWorldState();
            FreeLookModules.clearWorldState();
            AutoCrystalModules.clearWorldState();
            AutoShieldBreaker.clearWorldState();
            TargetHunterModules.clearWorldState();
            FreecamModules.disable();
            FlyModules.disable(Minecraft.getInstance());
            BoatFlyModules.disable();
            MacroModule.stop();
        }
    }
}
