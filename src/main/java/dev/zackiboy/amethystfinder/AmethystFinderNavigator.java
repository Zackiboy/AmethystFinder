package dev.zackiboy.amethystfinder;

import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Catches module construction/init failures at the navigation boundary. */
public final class AmethystFinderNavigator {
    private AmethystFinderNavigator() {}

    public static void open(Supplier<? extends Screen> screenFactory) {
        Minecraft client = Minecraft.getInstance();
        try {
            client.setScreen(screenFactory.get());
        } catch (Throwable error) {
            showError(error);
        }
    }

    public static void showError(Throwable error) {
        System.err.println("[AmethystFinder] A module failed while opening or rendering.");
        error.printStackTrace();
        try {
            Minecraft.getInstance().setScreen(new AmethystFinderErrorScreen(error));
        } catch (Throwable fallbackError) {
            fallbackError.printStackTrace();
        }
    }
}
