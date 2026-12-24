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
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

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

        saveRuntimeSettings(properties);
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
        restoreRuntimeSettings(properties);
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

    /** Saves settings that are currently held in memory rather than a properties file. */
    private static void saveRuntimeSettings(Properties properties) {
        properties.setProperty("setting.autoCrystal.targetMode", AutoCrystalModules.getTargetMode().name());
        properties.setProperty("setting.autoCrystal.delay", Integer.toString(AutoCrystalModules.getActionDelayTicks()));
        properties.setProperty("setting.autoCrystal.autoSwitch", Boolean.toString(AutoCrystalModules.isAutoSwitchItems()));

        properties.setProperty("setting.autoAnchor.delay", Integer.toString(AutoAnchorMacro.getActionDelayTicks()));
        properties.setProperty("setting.autoAnchor.autoSwitch", Boolean.toString(AutoAnchorMacro.isAutoSwitchItems()));

        properties.setProperty("setting.autoTotem.threshold", Float.toString(AutoTotem.getThreshold()));
        properties.setProperty("setting.autoTotem.swapDelay", Integer.toString(AutoTotem.getSwapDelayTicks()));
        properties.setProperty("setting.surround.delay", Integer.toString(CombatModules.getActionDelayTicks()));
        properties.setProperty("setting.blockRefill.threshold", Integer.toString(AutoRefill.getThreshold()));
        properties.setProperty("setting.targetHunter.range", Integer.toString(TargetHunterModules.getRange()));
        properties.setProperty("setting.spectatorAlerts.radius", Integer.toString(AntiSpectatorMonitor.getRadius()));
        properties.setProperty("setting.playerRadar.range", Integer.toString(CombatAssistModules.getRadarRange()));
        properties.setProperty("setting.lowHealthAlerts.threshold",
                Float.toString(CombatAssistModules.getLowHealthThreshold()));

        properties.setProperty("setting.fly.speed", FlyModules.getSpeedLabel());
        properties.setProperty("setting.boatFly.speed", BoatFlyModules.getSpeedLabel());
        properties.setProperty("setting.boatFly.noClip", Boolean.toString(BoatFlyModules.isNoClip()));
        properties.setProperty("setting.freecam.speed", FreecamModules.getSpeedLabel());
        properties.setProperty("setting.freecam.noClip", Boolean.toString(FreecamModules.isNoClip()));
        properties.setProperty("setting.freeLook.distance", Double.toString(FreeLookModules.getDistance()));
        properties.setProperty("setting.freeLook.throughWalls", Boolean.toString(FreeLookModules.isThroughWalls()));
        properties.setProperty("setting.freeLook.sensitivity", FreeLookModules.getSensitivityLabel());
        properties.setProperty("setting.freeLook.invertVertical", Boolean.toString(FreeLookModules.isInvertVertical()));
        properties.setProperty("setting.autoSprint.onlyOnGround",
                Boolean.toString(CombatAssistModules.isSprintOnlyOnGround()));
    }

    /** Restores memory-backed controls by moving their existing cyclic selectors to saved values. */
    private static void restoreRuntimeSettings(Properties properties) {
        cycleString(() -> AutoCrystalModules.getTargetMode().name(),
                AutoCrystalModules::cycleTargetMode,
                properties.getProperty("setting.autoCrystal.targetMode"), 8);
        cycleInt(AutoCrystalModules::getActionDelayTicks, AutoCrystalModules::cycleActionDelayTicks,
                properties, "setting.autoCrystal.delay", 20);
        setBoolean(AutoCrystalModules::isAutoSwitchItems,
                AutoCrystalModules::toggleAutoSwitchItems, properties, "setting.autoCrystal.autoSwitch");

        cycleInt(AutoAnchorMacro::getActionDelayTicks, AutoAnchorMacro::cycleActionDelayTicks,
                properties, "setting.autoAnchor.delay", 20);
        setBoolean(AutoAnchorMacro::isAutoSwitchItems,
                AutoAnchorMacro::toggleAutoSwitchItems, properties, "setting.autoAnchor.autoSwitch");

        cycleDouble(() -> AutoTotem.getThreshold(), AutoTotem::cycleThreshold,
                properties, "setting.autoTotem.threshold", 12);
        cycleInt(AutoTotem::getSwapDelayTicks, AutoTotem::cycleSwapDelayTicks,
                properties, "setting.autoTotem.swapDelay", 30);
        cycleInt(CombatModules::getActionDelayTicks, CombatModules::cycleActionDelayTicks,
                properties, "setting.surround.delay", 20);
        cycleInt(AutoRefill::getThreshold, AutoRefill::cycleThreshold,
                properties, "setting.blockRefill.threshold", 8);
        cycleInt(TargetHunterModules::getRange, TargetHunterModules::cycleRange,
                properties, "setting.targetHunter.range", 12);
        cycleInt(AntiSpectatorMonitor::getRadius, AntiSpectatorMonitor::cycleRadius,
                properties, "setting.spectatorAlerts.radius", 20);
        cycleInt(CombatAssistModules::getRadarRange, CombatAssistModules::cycleRadarRange,
                properties, "setting.playerRadar.range", 8);
        cycleDouble(() -> CombatAssistModules.getLowHealthThreshold(),
                CombatAssistModules::cycleLowHealthThreshold,
                properties, "setting.lowHealthAlerts.threshold", 12);

        cycleString(FlyModules::getSpeedLabel, FlyModules::cycleSpeed,
                properties.getProperty("setting.fly.speed"), 12);
        cycleString(BoatFlyModules::getSpeedLabel, BoatFlyModules::cycleSpeed,
                properties.getProperty("setting.boatFly.speed"), 12);
        setBoolean(BoatFlyModules::isNoClip, BoatFlyModules::toggleNoClip,
                properties, "setting.boatFly.noClip");
        cycleString(FreecamModules::getSpeedLabel, FreecamModules::cycleSpeed,
                properties.getProperty("setting.freecam.speed"), 16);
        setBoolean(FreecamModules::isNoClip, FreecamModules::toggleNoClip,
                properties, "setting.freecam.noClip");
        cycleDouble(FreeLookModules::getDistance, FreeLookModules::cycleDistance,
                properties, "setting.freeLook.distance", 16);
        setBoolean(FreeLookModules::isThroughWalls, FreeLookModules::toggleThroughWalls,
                properties, "setting.freeLook.throughWalls");
        cycleString(FreeLookModules::getSensitivityLabel, FreeLookModules::cycleSensitivity,
                properties.getProperty("setting.freeLook.sensitivity"), 12);
        setBoolean(FreeLookModules::isInvertVertical, FreeLookModules::toggleInvertVertical,
                properties, "setting.freeLook.invertVertical");
        setBoolean(CombatAssistModules::isSprintOnlyOnGround,
                CombatAssistModules::toggleSprintOnlyOnGround,
                properties, "setting.autoSprint.onlyOnGround");
    }

    private static void cycleInt(IntSupplier getter, Runnable cycle,
                                 Properties properties, String key, int maxCycles) {
        String value = properties.getProperty(key);
        if (value == null) return;
        try {
            int desired = Integer.parseInt(value);
            for (int i = 0; i < maxCycles && getter.getAsInt() != desired; i++) cycle.run();
        } catch (NumberFormatException ignored) {
            // Ignore a malformed individual setting and continue loading the rest.
        }
    }

    private static void cycleDouble(DoubleSupplier getter, Runnable cycle,
                                    Properties properties, String key, int maxCycles) {
        String value = properties.getProperty(key);
        if (value == null) return;
        try {
            double desired = Double.parseDouble(value);
            for (int i = 0; i < maxCycles
                    && Math.abs(getter.getAsDouble() - desired) > 0.0001; i++) {
                cycle.run();
            }
        } catch (NumberFormatException ignored) {
            // Ignore a malformed individual setting and continue loading the rest.
        }
    }

    private static void cycleString(Supplier<String> getter, Runnable cycle,
                                    String desired, int maxCycles) {
        if (desired == null || desired.isBlank()) return;
        for (int i = 0; i < maxCycles && !desired.equals(getter.get()); i++) cycle.run();
    }

    private static void setBoolean(BooleanSupplier getter, Runnable toggle,
                                   Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null) return;
        boolean desired = Boolean.parseBoolean(value);
        if (getter.getAsBoolean() != desired) toggle.run();
    }

    private static boolean isManagedConfigFile(Path path) {
        return isManagedConfigFileName(path.getFileName().toString());
    }

    private static boolean isManagedConfigFileName(String name) {
        return name.endsWith(".properties")
                && (name.equals("amethystfinder.properties")
                    || name.startsWith("amethystfinder-")
                    || name.startsWith("shadow-client-"));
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
