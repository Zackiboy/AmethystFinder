package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;

/** Client-only brightness override that restores the user's original gamma. */
public final class FullbrightModules {
    private static boolean enabled;
    private static double previousGamma = 1.0;

    private FullbrightModules() {}

    public static boolean isEnabled() { return enabled; }

    public static void toggle(Minecraft client) {
        if (client == null || client.options == null) return;
        if (enabled) {
            disable(client);
            return;
        }
        previousGamma = client.options.gamma().get();
        enabled = true;
        client.options.gamma().set(16.0);
    }

    public static void disable(Minecraft client) {
        if (client != null && client.options != null && enabled) {
            client.options.gamma().set(previousGamma);
        }
        enabled = false;
    }
}
