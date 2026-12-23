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
        ClientLifecycleEvents.CLIENT_STARTED.register(
                client -> client.getSoundManager().addListener(SoundFinderTracker::onSoundPlayed));

        AmethystFinderKeybinds.register();

        ClientChunkEvents.CHUNK_LOAD.register((world, chunk) -> {
            handleWorldChange(world);
            if (world.dimension() == Level.OVERWORLD) {
                AmethystChunkScanner.onChunkLoaded(chunk);
                BlockEspScanner.onChunkLoaded(chunk);
                SusChunkScanner.onChunkLoaded(chunk);
            }
        });
        ClientChunkEvents.CHUNK_UNLOAD.register((world, chunk) -> {
            if (world.dimension() == Level.OVERWORLD) {
                AmethystChunkScanner.onChunkUnloaded(chunk);
                BlockEspScanner.onChunkUnloaded(chunk);
                SusChunkScanner.onChunkUnloaded(chunk);
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            handleWorldChange(client.level);
            while (AmethystFinderKeybinds.consumeOpenMenu()) {
                if (client.player != null && client.screen == null) {
                    AmethystFinderNavigator.open(AmethystFinderMenuScreen::new);
                }
            }
            while (AmethystFinderKeybinds.consumeMinimap()) {
                AmethystFinderUiConfig.toggleMinimap();
            }
            while (AmethystFinderKeybinds.consumeCombatHud()) {
                AmethystFinderPvpToolkitScreen.toggleHud();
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
            BlockEspScanner.tick();
            SusChunkScanner.tick(client);
            BaseFinderModules.tick(client);
            AmethystChunkScanner.refreshKnownClusters(client);
            SoundFinderTracker.getRecentMarkers();
            AutoTotem.tick(client);
            AutoAnchorMacro.tick(client);
            AutoCrystalModules.tick(client);
            AutoShieldBreaker.tick(client);
            CombatModules.tick(client);
            CombatAssistModules.tick(client);
            UtilityAutomationModules.tick(client);
            ServerAutomationModules.tick(client);
            FreecamModules.tick(client);
            AutoRefill.tick(client);
            AntiSpectatorMonitor.tick(client);
            ClientExtrasModules.tick(client);
        });

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("amethystfinder", "hud"),
                (graphics, deltaTracker) -> {
                    Minecraft client = Minecraft.getInstance();
                    if (client.level != null && client.player != null) {
                        AmethystFinderUiConfig.Theme theme = AmethystFinderUiConfig.theme();
                        graphics.drawString(client.font, "Shadow Client", 8, 8, theme.accent(), true);
                        AmethystFinderMinimap.render(graphics, client);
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

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("amethystfinder", "player_radar"),
                (graphics, deltaTracker) -> {
                    Minecraft client = Minecraft.getInstance();
                    if (!CombatAssistModules.isPlayerRadarEnabled()
                            || client.level == null || client.player == null) {
                        return;
                    }

                    List<Player> nearby = CombatAssistModules.getNearbyPlayers(client);
                    int visible = Math.min(6, nearby.size());
                    int left = 7;
                    int top = 75;
                    int bottom = top + 20 + visible * 13;
                    graphics.fill(left, top, 190, bottom, 0xB9101726);
                    graphics.fill(left, top, 190, top + 2, 0xFF55DDFF);
                    graphics.drawString(client.font,
                            "PLAYER RADAR  " + visible + "/" + nearby.size()
                                    + "  (" + CombatAssistModules.getRadarRange() + "b)",
                            left + 6, top + 6, 0xFF55DDFF, true);

                    for (int i = 0; i < visible; i++) {
                        Player other = nearby.get(i);
                        String name = other.getName().getString();
                        if (name.length() > 14) {
                            name = name.substring(0, 11) + "...";
                        }
                        int distance = Math.round(client.player.distanceTo(other));
                        String line = name + "  " + CombatAssistModules.directionTo(client.player, other)
                                + "  " + distance + "b  " + Math.round(other.getHealth()) + "HP";
                        graphics.drawString(client.font, line, left + 6, top + 21 + i * 13,
                                0xFFFFFFFF, true);
                    }
                });

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("amethystfinder", "base_finder_hud"),
                (graphics, deltaTracker) -> {
                    Minecraft client = Minecraft.getInstance();
                    if (!BaseFinderModules.isHudEnabled()
                            || client.level == null || client.player == null) {
                        return;
                    }

                    int left = 7;
                    int top = 160;
                    graphics.fill(left, top, 230, top + 42, 0xB9101726);
                    graphics.fill(left, top, 230, top + 2, 0xFF55DDFF);
                    graphics.drawString(client.font,
                            "STORAGE HUNT  " + BaseFinderModules.getStorageCount()
                                    + " containers  /  " + BaseFinderModules.getBaseClueCount() + " clues",
                            left + 6, top + 7, 0xFF55DDFF, true);

                    var nearest = BaseFinderModules.getNearestStorage();
                    if (nearest == null) {
                        graphics.drawString(client.font, "No scanned storage in loaded chunks.",
                                left + 6, top + 23, 0xFFFFFFFF, true);
                    } else {
                        int distance = Math.round((float) Math.sqrt(
                                client.player.blockPosition().distSqr(nearest)));
                        graphics.drawString(client.font,
                                "Nearest: " + nearest.getX() + " " + nearest.getY() + " "
                                        + nearest.getZ() + "  (" + distance + "m)",
                                left + 6, top + 23, 0xFFFFFFFF, true);
                    }
                });

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("amethystfinder", "client_extras_hud"),
                (graphics, deltaTracker) ->
                        ClientExtrasModules.renderHud(graphics, Minecraft.getInstance()));

        ClientLifecycleEvents.CLIENT_STOPPING.register(ClientExtrasModules::restoreZoom);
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
            AutoCrystalModules.clearWorldState();
            AutoShieldBreaker.clearWorldState();
            FreecamModules.disable();
        }
    }
}
