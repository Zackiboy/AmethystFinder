package dev.zackiboy.amethystfinder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

/** All Shadow Client hotkeys, registered in Minecraft's Controls screen. */
public final class AmethystFinderKeybinds {
    private static KeyMapping.Category category;
    private static KeyMapping openMenu, toggleMinimap, toggleCombatHud, toggleCombatMaster, usePearl, swapElytra, toggleFreecam;
    // Player tracers are configured from the Player ESP dropdown, not a separate module.
    private static final Map<String, KeyMapping> MODULE_TOGGLES = new LinkedHashMap<>();
    private static final Path KEYBIND_RESET_MARKER = FabricLoader.getInstance()
            .getConfigDir().resolve("shadow-client-module-keybinds-reset-v1.done");
    private AmethystFinderKeybinds() {}

    public static void register() {
        category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("amethystfinder", "general"));
        openMenu = register("key.amethystfinder.open_movable_menu", GLFW.GLFW_KEY_RIGHT_SHIFT);
        toggleMinimap = register("key.amethystfinder.toggle_minimap", GLFW.GLFW_KEY_UNKNOWN);
        toggleCombatHud = register("key.amethystfinder.toggle_combat_hud", GLFW.GLFW_KEY_UNKNOWN);
        toggleCombatMaster = register("key.amethystfinder.toggle_combat_master", GLFW.GLFW_KEY_UNKNOWN);
        usePearl = register("key.amethystfinder.use_pearl", GLFW.GLFW_KEY_UNKNOWN);
        swapElytra = register("key.amethystfinder.swap_elytra", GLFW.GLFW_KEY_UNKNOWN);
        toggleFreecam = register("key.amethystfinder.toggle_freecam", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("fly", "key.amethystfinder.toggle_fly", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("boat_fly", "key.amethystfinder.toggle_boat_fly", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("board", "key.amethystfinder.open_board", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("shadow_client", "key.amethystfinder.toggle_shadow_client", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("free_look", "key.amethystfinder.toggle_free_look", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("surface_markers", "key.amethystfinder.toggle_surface_markers", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("auto_totem", "key.amethystfinder.toggle_auto_totem", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("auto_crystal", "key.amethystfinder.toggle_auto_crystal", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("auto_anchor", "key.amethystfinder.toggle_auto_anchor", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("spectator_alerts", "key.amethystfinder.toggle_spectator_alerts", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("player_radar", "key.amethystfinder.toggle_player_radar", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("shield_breaker", "key.amethystfinder.toggle_shield_breaker", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("advanced_base_clues", "key.amethystfinder.toggle_advanced_base_clues", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("netherite_finder", "key.amethystfinder.toggle_netherite_finder", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("light_finder", "key.amethystfinder.toggle_light_finder", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("player_esp", "key.amethystfinder.toggle_player_esp", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("mob_esp", "key.amethystfinder.toggle_mob_esp", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("name_protect", "key.amethystfinder.toggle_name_protect", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("auto_sprint", "key.amethystfinder.toggle_auto_sprint", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("auto_firework", "key.amethystfinder.toggle_auto_firework", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("zoom", "key.amethystfinder.toggle_zoom", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("auto_mine", "key.amethystfinder.toggle_auto_mine", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("auto_tool", "key.amethystfinder.toggle_auto_tool", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("macro", "key.amethystfinder.toggle_macro", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("auto_eat", "key.amethystfinder.toggle_auto_eat", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("auto_tpa", "key.amethystfinder.toggle_auto_tpa", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("storage_esp", "key.amethystfinder.toggle_storage_esp", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("base_clues", "key.amethystfinder.toggle_base_clues", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("storage_hud", "key.amethystfinder.toggle_storage_hud", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("sus_chunk", "key.amethystfinder.toggle_sus_chunk", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("surround", "key.amethystfinder.toggle_surround", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("auto_refill", "key.amethystfinder.toggle_auto_refill", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("block_esp", "key.amethystfinder.toggle_block_esp", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("sound_finder", "key.amethystfinder.toggle_sound_finder", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("coordinates_hud", "key.amethystfinder.toggle_coordinates_hud", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("armour_hud", "key.amethystfinder.toggle_armour_hud", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("totem_counter", "key.amethystfinder.toggle_totem_counter", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("threat_counter", "key.amethystfinder.toggle_threat_counter", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("player_tracers", "key.amethystfinder.toggle_player_tracers", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("low_health_alerts", "key.amethystfinder.toggle_low_health_alerts", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("network_hud", "key.amethystfinder.toggle_network_hud", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("auto_relog", "key.amethystfinder.toggle_auto_relog", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("local_identity", "key.amethystfinder.open_local_identity", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("fullbright", "key.amethystfinder.toggle_fullbright", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("custom_sky", "key.amethystfinder.toggle_custom_sky", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("custom_lighting", "key.amethystfinder.toggle_custom_lighting", GLFW.GLFW_KEY_UNKNOWN);
        registerModule("target_hunter", "key.amethystfinder.toggle_target_hunter", GLFW.GLFW_KEY_UNKNOWN);
    }

    /**
     * Clears module shortcuts left behind in options.txt by older releases.
     * Run once after Minecraft has loaded its saved options. Right Shift, the
     * menu-opening shortcut, is deliberately kept so the player can configure keys.
     */
    public static void resetSavedModuleBindingsOnce(Minecraft client) {
        if (client == null || Files.exists(KEYBIND_RESET_MARKER)) return;

        InputConstants.Key unbound =
                InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_UNKNOWN);

        for (KeyMapping mapping : MODULE_TOGGLES.values()) {
            mapping.setKey(unbound);
        }
        for (KeyMapping mapping : new KeyMapping[] {
                toggleMinimap, toggleCombatHud, toggleCombatMaster,
                usePearl, swapElytra, toggleFreecam
        }) {
            if (mapping != null) mapping.setKey(unbound);
        }

        KeyMapping.resetMapping();
        client.options.save();

        try {
            Files.createDirectories(KEYBIND_RESET_MARKER.getParent());
            Files.writeString(KEYBIND_RESET_MARKER,
                    "Completed one-time cleanup of old Shadow Client module keybinds.\n");
            System.out.println("[Shadow Client] Cleared old module keybinds. Right Shift still opens the menu.");
        } catch (IOException exception) {
            // Without a marker the cleanup safely retries at the next startup.
            System.err.println("[Shadow Client] Could not save keybind migration marker: "
                    + exception.getMessage());
        }
    }

    private static KeyMapping register(String translationKey, int defaultKey) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(translationKey, InputConstants.Type.KEYSYM, defaultKey, category));
    }
    private static void registerModule(String id, String translationKey, int defaultKey) {
        MODULE_TOGGLES.put(id, register(translationKey, defaultKey));
    }

    public static void processModuleToggles(Minecraft client) {
        for (Map.Entry<String, KeyMapping> entry : MODULE_TOGGLES.entrySet()) {
            while (entry.getValue().consumeClick()) {
                if (client == null || client.player == null || client.screen != null) continue;
                toggleModuleById(entry.getKey(), client);
            }
        }
    }

    public static void toggleModuleById(String id, Minecraft client) {
        switch (id) {
            case "combat_master" -> CombatMasterSwitch.toggle(client);
            case "elytra_swap" -> MovementSwapModules.toggleElytraChestplate(client);
            case "key_pearl" -> UtilityAutomationModules.usePearl(client);
            case "combat_hud" -> AmethystFinderPvpToolkitScreen.toggleHud();
            case "minimap" -> AmethystFinderUiConfig.toggleMinimap();
            case "freecam" -> FreecamModules.toggle(client);
            case "fly" -> FlyModules.toggle(client);
            case "boat_fly" -> BoatFlyModules.toggle(client);
            case "board" -> PlayerBoardScreen.open(client == null ? null : client.screen);
            case "block_refill" -> AutoRefill.setEnabled(!AutoRefill.isEnabled());
            case "container_sound_hunt" -> SoundFinderConfig.toggleModuleEnabled();
            case "amethyst_scanner" -> AmethystFinderConfig.setEnabled(!AmethystFinderConfig.isEnabled());
            case "shadow_client" -> AmethystFinderConfig.setEnabled(!AmethystFinderConfig.isEnabled());
            case "free_look" -> FreeLookModules.toggle(client);
            case "surface_markers" -> AmethystFinderConfig.setMarkersVisible(!AmethystFinderConfig.areMarkersVisible());
            case "auto_totem" -> AutoTotem.setEnabled(!AutoTotem.isEnabled());
            case "macro" -> {
                MacroModule.toggleEnabled(client);
                if (MacroModule.isEnabled() && client != null && client.screen != null) {
                    client.setScreen(null);
                }
            }
            case "auto_crystal" -> AutoCrystalModules.toggleEnabled();
            case "auto_anchor" -> AutoAnchorMacro.toggleEnabled();
            case "auto_relog" -> AutoRelogModules.setEnabled(!AutoRelogModules.isEnabled());
            case "local_identity" -> {
                if (client != null) client.setScreen(new LocalIdentityScreen(client.screen));
            }
            case "player_tracers" -> ReconModules.toggleTracers();
            case "low_health_alerts" -> CombatAssistModules.toggleLowHealthAlerts();
            case "network_hud" -> ClientExtrasModules.toggleNetworkHud();
            case "fullbright" -> FullbrightModules.toggle(client);
            case "custom_sky" -> WorldVisualModules.toggleSky();
            case "custom_lighting" -> WorldVisualModules.toggleLighting();
            case "target_hunter" -> TargetHunterModules.toggle();
            case "spectator_alerts" -> AntiSpectatorMonitor.toggleAlerts();
            case "player_radar" -> CombatAssistModules.setPlayerRadarEnabled(!CombatAssistModules.isPlayerRadarEnabled());
            case "shield_breaker" -> AutoShieldBreaker.toggleEnabled();
            case "advanced_base_clues" -> BaseFinderModules.toggleAdvancedClues();
            case "player_esp" -> ReconModules.togglePlayerEsp();
            case "mob_esp" -> ReconModules.toggleMobEsp();
            case "name_protect" -> ReconModules.toggleNameProtect();
            case "auto_sprint" -> CombatAssistModules.setAutoSprintEnabled(!CombatAssistModules.isAutoSprintEnabled());
            case "auto_firework" -> UtilityAutomationModules.toggleAutoFirework();
            case "zoom" -> ClientExtrasModules.toggleZoom(client);
            case "auto_mine" -> UtilityAutomationModules.toggleAutoMine();
            case "auto_tool" -> UtilityAutomationModules.toggleAutoTool();
            case "auto_eat" -> UtilityAutomationModules.toggleAutoEat();
            case "auto_tpa" -> ServerAutomationModules.toggleAutoTpa();
            case "storage_esp" -> BaseFinderModules.toggleStorageEsp();
            case "base_clues" -> BaseFinderModules.toggleBaseClues();
            case "storage_hud" -> BaseFinderModules.toggleHud();
            case "netherite_finder" -> SearchPresetModules.toggleNetheriteFinder();
            case "light_finder" -> SearchPresetModules.toggleLightFinder();
            case "sus_chunk" -> SusChunkFinderConfig.setEnabled(!SusChunkFinderConfig.isEnabled());
            case "surround" -> CombatModules.setSurroundEnabled(!CombatModules.isSurroundEnabled());
            case "auto_refill" -> AutoRefill.setEnabled(!AutoRefill.isEnabled());
            case "block_esp" -> BlockEspConfig.toggleModuleEnabled();
            case "sound_finder" -> SoundFinderConfig.toggleModuleEnabled();
            case "coordinates_hud" -> ClientExtrasModules.toggleCoordinatesHud();
            case "armour_hud" -> ClientExtrasModules.toggleArmourHud();
            case "totem_counter" -> ClientExtrasModules.toggleTotemCounter();
            case "threat_counter" -> ClientExtrasModules.toggleThreatCounter();
            default -> { }
        }
    }

    /** Name of a module keybind for the expanded module settings panel. */
    public static String moduleKeyName(String id) {
        KeyMapping mapping = mappingForModule(id);
        return mapping == null ? null : mapping.getTranslatedKeyMessage().getString();
    }

    /** Rebinds the safe utility / visual module controls from the ClickGUI. */
    public static boolean setModuleKey(String id, int keyCode) {
        KeyMapping mapping = mappingForModule(id);
        if (mapping == null) return false;
        mapping.setKey(InputConstants.Type.KEYSYM.getOrCreate(keyCode));
        KeyMapping.resetMapping();
        Minecraft client = Minecraft.getInstance();
        if (client != null) client.options.save();
        return true;
    }

    private static KeyMapping mappingForModule(String id) {
        return switch (id) {
            case "combat_master" -> toggleCombatMaster;
            case "elytra_swap" -> swapElytra;
            case "key_pearl" -> usePearl;
            case "combat_hud" -> toggleCombatHud;
            case "minimap" -> toggleMinimap;
            case "freecam" -> toggleFreecam;
            case "amethyst_scanner" -> MODULE_TOGGLES.get("shadow_client");
            case "block_refill" -> MODULE_TOGGLES.get("auto_refill");
            case "container_sound_hunt" -> MODULE_TOGGLES.get("sound_finder");
            default -> MODULE_TOGGLES.get(id);
        };
    }

    public static boolean consumeOpenMenu() { return openMenu != null && openMenu.consumeClick(); }
    public static boolean consumeMinimap() { return toggleMinimap != null && toggleMinimap.consumeClick(); }
    public static boolean consumeCombatHud() { return toggleCombatHud != null && toggleCombatHud.consumeClick(); }
    public static boolean consumeCombatMaster() { return toggleCombatMaster != null && toggleCombatMaster.consumeClick(); }
    public static String combatMasterName() { return keyName(toggleCombatMaster); }
    public static boolean consumePearl() { return usePearl != null && usePearl.consumeClick(); }
    public static boolean consumeElytraSwap() { return swapElytra != null && swapElytra.consumeClick(); }
    public static boolean consumeFreecam() { return toggleFreecam != null && toggleFreecam.consumeClick(); }
    public static String openMenuName() { return keyName(openMenu); }
    public static String minimapName() { return keyName(toggleMinimap); }
    public static String combatHudName() { return keyName(toggleCombatHud); }
    public static String pearlName() { return keyName(usePearl); }
    public static String elytraName() { return keyName(swapElytra); }
    public static String freecamName() { return keyName(toggleFreecam); }
    private static String keyName(KeyMapping mapping) {
        return mapping == null ? "Not registered" : mapping.getTranslatedKeyMessage().getString();
    }
}
