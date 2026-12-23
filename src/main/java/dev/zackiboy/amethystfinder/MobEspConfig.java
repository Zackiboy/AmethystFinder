package dev.zackiboy.amethystfinder;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** Persistent per-mob selection for Mob ESP. */
public final class MobEspConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("amethystfinder-mob-esp.properties");
    private static final Set<String> DISABLED = new HashSet<>();

    static { load(); }
    private MobEspConfig() {}

    public static synchronized boolean isEnabled(EntityType<?> type) {
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
        return !DISABLED.contains(id);
    }

    public static synchronized boolean isEnabled(String id) {
        return !DISABLED.contains(id);
    }

    public static synchronized void toggle(String id) {
        if (!DISABLED.remove(id)) {
            DISABLED.add(id);
        }
        save();
    }

    public static List<MobEntry> entries() {
        List<MobEntry> entries = new ArrayList<>();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (type.getCategory() == MobCategory.MISC) continue;
            String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
            entries.add(new MobEntry(id, type));
        }
        entries.sort(Comparator.comparing(MobEntry::id));
        return List.copyOf(entries);
    }

    private static synchronized void load() {
        if (!Files.exists(FILE)) return;
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(FILE)) {
            properties.load(input);
            for (String key : properties.stringPropertyNames()) {
                if (key.startsWith("disabled.")
                        && Boolean.parseBoolean(properties.getProperty(key))) {
                    DISABLED.add(key.substring("disabled.".length()));
                }
            }
        } catch (IOException exception) {
            System.err.println("[Shadow Client] Could not load Mob ESP selection: " + exception.getMessage());
        }
    }

    private static synchronized void save() {
        Properties properties = new Properties();
        for (String id : DISABLED) properties.setProperty("disabled." + id, "true");
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream output = Files.newOutputStream(FILE)) {
                properties.store(output, "Shadow Client Mob ESP selection");
            }
        } catch (IOException exception) {
            System.err.println("[Shadow Client] Could not save Mob ESP selection: " + exception.getMessage());
        }
    }

    public record MobEntry(String id, EntityType<?> type) {}
}
