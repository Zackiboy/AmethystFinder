package dev.zackiboy.amethystfinder;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

/** Key mappings are registered with Minecraft so players can rebind them in Controls. */
public final class AmethystFinderKeybinds {
    private static KeyMapping.Category category;
    private static KeyMapping openMenu;
    private static KeyMapping toggleMinimap;
    private static KeyMapping toggleCombatHud;
    private static KeyMapping usePearl;
    private static KeyMapping swapElytra;
    private static KeyMapping selectMace;
    private static KeyMapping toggleFreecam;

    private AmethystFinderKeybinds() {}

    public static void register() {
        category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("amethystfinder", "general"));
        openMenu = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.amethystfinder.open_menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, category));
        toggleMinimap = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.amethystfinder.toggle_minimap", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, category));
        toggleCombatHud = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.amethystfinder.toggle_combat_hud", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, category));
        usePearl = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.amethystfinder.use_pearl", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_P, category));
        swapElytra = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.amethystfinder.swap_elytra", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, category));
        selectMace = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.amethystfinder.select_mace", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, category));
        toggleFreecam = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.amethystfinder.toggle_freecam", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F7, category));
    }

    public static boolean consumeOpenMenu() { return openMenu != null && openMenu.consumeClick(); }
    public static boolean consumeMinimap() { return toggleMinimap != null && toggleMinimap.consumeClick(); }
    public static boolean consumeCombatHud() { return toggleCombatHud != null && toggleCombatHud.consumeClick(); }
    public static boolean consumePearl() { return usePearl != null && usePearl.consumeClick(); }
    public static boolean consumeElytraSwap() { return swapElytra != null && swapElytra.consumeClick(); }
    public static boolean consumeMaceSwap() { return selectMace != null && selectMace.consumeClick(); }
    public static boolean consumeFreecam() { return toggleFreecam != null && toggleFreecam.consumeClick(); }

    public static String openMenuName() { return keyName(openMenu); }
    public static String minimapName() { return keyName(toggleMinimap); }
    public static String combatHudName() { return keyName(toggleCombatHud); }
    public static String pearlName() { return keyName(usePearl); }
    public static String elytraName() { return keyName(swapElytra); }
    public static String maceName() { return keyName(selectMace); }
    public static String freecamName() { return keyName(toggleFreecam); }

    private static String keyName(KeyMapping mapping) {
        return mapping == null ? "Not registered" : mapping.getTranslatedKeyMessage().getString();
    }
}
