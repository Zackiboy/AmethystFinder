package dev.zackiboy.amethystfinder;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Named local profiles for module toggles and Shadow Client's on-disk settings.
 * Only Shadow Client / AmethystFinder property files are included in snapshots.
 */
public final class ConfigProfileManager {
    private static final Path CONFIG_DIR = FabricLoader.getInstance().getConfigDir();
    private static final Path PROFILE_DIR = CONFIG_DIR.resolve("shadow-client-profiles");
    private static final Set<String> SKIP_MODULES = Set.of(
            "elytra_swap", "key_pearl", "board", "local_identity", "macro",
            "amethyst_scanner", "container_sound_hunt"
    );

    private ConfigProfileManager() {}

    public static List<String> listProfiles() throws IOException {
        if (!Files.isDirectory(PROFILE_DIR)) return List.of();
        try (var paths = Files.list(PROFILE_DIR)) {
            return paths.filter(Files::isDirectory)
                    .filter(path -> Files.isRegularFile(path.resolve("profile.properties")))
                    .map(path -> path.getFileName().toString())
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .toList();
        }
    }

    public static void saveProfile(String requestedName, Minecraft client) throws IOException {
        String name = validateName(requestedName);
        if (client == null || client.player == null || client.level == null) {
            throw new IOException("Join a world before saving a profile.");
        }

        Path directory = PROFILE_DIR.resolve(name);
        Path snapshot = directory.resolve("settings");
        Files.createDirectories(snapshot);
        clearDirectory(snapshot);

        Properties properties = new Properties();
        properties.setProperty("format", "1");
        properties.setProperty("name", name);

        int moduleCount = 0;
        boolean combatEnabled = CombatMasterSwitch.isEnabled();
        for (String category : AmethystFinderHud.categoryIds()) {
            for (AmethystFinderHud.ModuleEntry entry : AmethystFinderHud.modules(category)) {
                String id = entry.id();
                if (!isProfileModule(id)) continue;
                if ("combat".equals(category) && !"combat_master".equals(id)
                        && !combatEnabled) {
                    continue;
                }
                properties.setProperty("module." + id, Boolean.toString(entry.enabled()));
                moduleCount++;
            }
        }

        List<String> configFiles = copyConfigFiles(snapshot);
        properties.setProperty("config.count", Integer.toString(configFiles.size()));
        for (int i = 0; i < configFiles.size(); i++) {
            properties.setProperty("config." + i, configFiles.get(i));
        }

        try (OutputStream output = Files.newOutputStream(directory.resolve("profile.properties"))) {
            properties.store(output, "Shadow Client profile");
        }
    }

    public static LoadResult loadProfile(String requestedName, Minecraft client) throws IOException {
        String name = validateName(requestedName);
        if (client == null || client.player == null || client.level == null) {
            throw new IOException("Join a world before loading a profile.");
        }

        Path directory = PROFILE_DIR.resolve(name);
        Path profileFile = directory.resolve("profile.properties");
        if (!Files.isRegularFile(profileFile)) {
            throw new IOException("No saved profile named '" + name + "'.");
        }

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(profileFile)) {
            properties.load(input);
        }
        if (!"1".equals(properties.getProperty("format"))) {
            throw new IOException("This profile version is not supported.");
        }

        Screen previousScreen = client.screen;
        int togglesChanged = applyModuleStates(properties, client, previousScreen);
        int filesRestored = restoreConfigFiles(directory.resolve("settings"), properties);
        if (previousScreen != null && client.screen != previousScreen) {
            client.setScreen(previousScreen);
        }

        return new LoadResult(name, togglesChanged, filesRestored);
    }

    private static int applyModuleStates(Properties properties, Minecraft client,
                                         Screen previousScreen) {
        int changed = 0;
        // The category list places Combat Switch first, so it is applied before its children.
        for (String category : AmethystFinderHud.categoryIds()) {
            for (AmethystFinderHud.ModuleEntry entry : AmethystFinderHud.modules(category)) {
                String id = entry.id();
                if (!isProfileModule(id)) continue;

                String saved = properties.getProperty("module." + id);
                if (saved == null) continue;

                // When the master switch is OFF, child modules are deliberately left
                // untouched; they remain paused and retain their individual preferences.
                if ("combat".equals(category) && !"combat_master".equals(id)
                        && !CombatMasterSwitch.isEnabled()) {
                    continue;
                }

                boolean desired = Boolean.parseBoolean(saved);
                Boolean current = currentState(id);
                if (current != null && current != desired) {
                    AmethystFinderKeybinds.toggleModuleById(id, client);
                    changed++;
                }
            }
        }

        if (previousScreen != null && client.screen != previousScreen) {
            client.setScreen(previousScreen);
        }
        return changed;
    }

    private static Boolean currentState(String moduleId) {
        for (String category : AmethystFinderHud.categoryIds()) {
            for (AmethystFinderHud.ModuleEntry entry : AmethystFinderHud.modules(category)) {
                if (entry.id().equals(moduleId)) return entry.enabled();
            }
        }
        return null;
    }

    private static boolean isProfileModule(String id) {
        return !SKIP_MODULES.contains(id);
    }

    private static List<String> copyConfigFiles(Path snapshot) throws IOException {
        List<String> names = new ArrayList<>();
        try (var paths = Files.list(CONFIG_DIR)) {
            for (Path source : paths.filter(Files::isRegularFile)
                    .filter(ConfigProfileManager::isManagedConfigFile)
                    .sorted(Comparator.comparing(path -> path.getFileName().toString()))
                    .toList()) {
                String name = source.getFileName().toString();
                Files.copy(source, snapshot.resolve(name), StandardCopyOption.REPLACE_EXISTING);
                names.add(name);
            }
        }
        return names;
    }

    private static int restoreConfigFiles(Path snapshot, Properties properties) throws IOException {
        int count = Integer.parseInt(properties.getProperty("config.count", "0"));
        if (count < 0 || count > 128) throw new IOException("Invalid config file list.");
        Set<String> expected = new HashSet<>();
        for (int i = 0; i < count; i++) {
            String name = properties.getProperty("config." + i);
            if (name == null || !isManagedConfigFileName(name)) {
                throw new IOException("The profile contains an invalid config file name.");
            }
            expected.add(name);
        }

        // Remove only Shadow Client / AmethystFinder config files absent from this profile.
        try (var paths = Files.list(CONFIG_DIR)) {
            for (Path current : paths.filter(Files::isRegularFile)
                    .filter(ConfigProfileManager::isManagedConfigFile).toList()) {
                if (!expected.contains(current.getFileName().toString())) {
                    Files.deleteIfExists(current);
                }
            }
        }

        int restored = 0;
        for (String name : expected) {
            Path source = snapshot.resolve(name);
            if (!Files.isRegularFile(source)) {
                throw new IOException("Missing saved settings file: " + name);
            }
            Files.copy(source, CONFIG_DIR.resolve(name), StandardCopyOption.REPLACE_EXISTING);
            restored++;
        }
        return restored;
    }

    private static boolean isManagedConfigFile(Path path) {
        return isManagedConfigFileName(path.getFileName().toString());
    }

    private static boolean isManagedConfigFileName(String name) {
        return name.endsWith(".properties")
                && (name.startsWith("amethystfinder-") || name.startsWith("shadow-client-"));
    }

    private static void clearDirectory(Path directory) throws IOException {
        try (var paths = Files.list(directory)) {
            for (Path path : paths.toList()) {
                if (Files.isRegularFile(path)) Files.deleteIfExists(path);
            }
        }
    }

    private static String validateName(String requestedName) throws IOException {
        if (requestedName == null) throw new IOException("Enter a profile name.");
        String name = requestedName.trim();
        if (!name.matches("[A-Za-z0-9 _-]{1,32}") || name.equals(".") || name.equals("..")) {
            throw new IOException("Use 1-32 letters, numbers, spaces, '_' or '-'.");
        }
        return name;
    }

    public record LoadResult(String name, int togglesChanged, int settingsFilesRestored) {}
}
