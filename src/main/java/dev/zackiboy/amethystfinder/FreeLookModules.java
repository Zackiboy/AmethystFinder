package dev.zackiboy.amethystfinder;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/** Independent orbit camera that leaves the local player's facing direction unchanged. */
public final class FreeLookModules {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("shadow-client-free-look.properties");
    private static final double[] DISTANCES = {2.0, 3.0, 4.0, 5.0, 6.0, 8.0, 10.0};
    private static final double[] SENSITIVITIES = {0.5, 0.75, 1.0, 1.25, 1.5};

    private static boolean enabled;
    private static boolean throughWalls;
    private static boolean invertVertical;
    private static int distanceIndex = 2;
    private static int sensitivityIndex = 2;
    private static float cameraYaw;
    private static float cameraPitch;

    static {
        load();
    }

    private FreeLookModules() {}

    public static boolean isEnabled() { return enabled; }
    public static double getDistance() {
        return DISTANCES[Math.floorMod(distanceIndex, DISTANCES.length)];
    }
    public static boolean isThroughWalls() { return throughWalls; }
    public static boolean isInvertVertical() { return invertVertical; }
    public static String getSensitivityLabel() {
        return String.format(java.util.Locale.ROOT, "%.2fx",
                SENSITIVITIES[Math.floorMod(sensitivityIndex, SENSITIVITIES.length)]);
    }
    public static float getCameraYaw() { return cameraYaw; }
    public static float getCameraPitch() { return cameraPitch; }

    public static void toggle(Minecraft client) {
        if (enabled) {
            enabled = false;
            return;
        }
        if (client == null || client.player == null || client.level == null) return;
        FreecamModules.disable();
        Player player = client.player;
        cameraYaw = player.getYRot();
        cameraPitch = player.getXRot();
        enabled = true;
    }

    public static void resetView(Minecraft client) {
        if (client == null || client.player == null) return;
        cameraYaw = client.player.getYRot();
        cameraPitch = client.player.getXRot();
    }

    /** Called from Entity.turn while the local player's camera is detached. */
    public static void applyMouseDelta(double yawDelta, double pitchDelta) {
        if (!enabled) return;
        double sensitivity = SENSITIVITIES[Math.floorMod(sensitivityIndex, SENSITIVITIES.length)];
        cameraYaw += (float) (yawDelta * 0.15 * sensitivity);
        double vertical = pitchDelta * 0.15 * sensitivity * (invertVertical ? -1.0 : 1.0);
        cameraPitch = (float) Math.max(-90.0, Math.min(90.0, cameraPitch + vertical));
    }

    public static void cycleDistance() {
        distanceIndex = (distanceIndex + 1) % DISTANCES.length;
        save();
    }

    public static void toggleThroughWalls() {
        throughWalls = !throughWalls;
        save();
    }

    public static void cycleSensitivity() {
        sensitivityIndex = (sensitivityIndex + 1) % SENSITIVITIES.length;
        save();
    }

    public static void toggleInvertVertical() {
        invertVertical = !invertVertical;
        save();
    }

    public static void disable() { enabled = false; }

    public static void clearWorldState() {
        enabled = false;
    }

    private static void load() {
        if (!Files.exists(FILE)) return;
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(FILE)) {
            properties.load(input);
            distanceIndex = Integer.parseInt(properties.getProperty("distance", "2"));
            sensitivityIndex = Integer.parseInt(properties.getProperty("sensitivity", "2"));
            throughWalls = Boolean.parseBoolean(properties.getProperty("throughWalls", "false"));
            invertVertical = Boolean.parseBoolean(properties.getProperty("invertVertical", "false"));
        } catch (IOException | NumberFormatException exception) {
            System.err.println("[Shadow Client] Could not load Free Look settings: " + exception.getMessage());
        }
    }

    private static void save() {
        Properties properties = new Properties();
        properties.setProperty("distance", Integer.toString(distanceIndex));
        properties.setProperty("sensitivity", Integer.toString(sensitivityIndex));
        properties.setProperty("throughWalls", Boolean.toString(throughWalls));
        properties.setProperty("invertVertical", Boolean.toString(invertVertical));
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream output = Files.newOutputStream(FILE)) {
                properties.store(output, "Shadow Client Free Look settings");
            }
        } catch (IOException exception) {
            System.err.println("[Shadow Client] Could not save Free Look settings: " + exception.getMessage());
        }
    }
}
