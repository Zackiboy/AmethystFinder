package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Master pause switch for the Combat category only.
 * Individual module preferences are preserved while the category is paused.
 */
public final class CombatMasterSwitch {
    private static boolean enabled = true;

    private CombatMasterSwitch() {}

    public static boolean isEnabled() {
        return enabled;
    }

    public static void toggle(Minecraft client) {
        setEnabled(!enabled, client);
    }

    public static void setEnabled(boolean value, Minecraft client) {
        if (enabled == value) return;
        enabled = value;

        if (!enabled) {
            // Cancel queued multi-step actions so none resume halfway through.
            AutoCrystalModules.clearWorldState();
            AutoAnchorMacro.clearWorldState();
            CombatModules.clearWorldState();
            AntiSpectatorMonitor.clearWorldState();
            TargetHunterModules.clearWorldState();

            // Shield Breaker can temporarily select an axe. Restore the user's slot now.
            AutoShieldBreaker.onCombatPaused(client);
        }

        if (client != null && client.player != null) {
            client.player.displayClientMessage(Component.literal(enabled
                    ? "[Shadow Client] Combat modules resumed."
                    : "[Shadow Client] Combat modules paused. Combat and inventory automation stopped."),
                    true);
        }
    }
}
