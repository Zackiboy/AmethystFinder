package dev.zackiboy.amethystfinder;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** Adds a configuration button in Mod Menu when that optional mod is installed. */
public final class AmethystFinderModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return AmethystFinderMenuScreen::new;
    }
}
