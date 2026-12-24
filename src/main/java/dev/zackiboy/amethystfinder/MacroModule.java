package dev.zackiboy.amethystfinder;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;

/**
 * A user-authored sequence of Minecraft keybind taps/holds.
 * Only Minecraft KeyMappings are triggered; this does not send operating-system input.
 */
public final class MacroModule {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("shadow-client-macro.properties");
    private static final int MAX_STEPS = 20;
    private static final int MAX_TICKS = 1200;
    private static final List<Step> STEPS = new ArrayList<>();

    private static boolean enabled;
    private static boolean loop;
    private static int stepIndex;
    private static long releaseAtTick;
    private static long waitUntilTick;
    private static int delayAfterHeld;
    private static InputConstants.Key heldKey;

    static { load(); }
    private MacroModule() {}

    public static synchronized boolean isEnabled() { return enabled; }
    public static synchronized boolean isLooping() { return loop; }
    public static synchronized List<Step> steps() { return List.copyOf(STEPS); }

    public static synchronized boolean addStep(int keyCode, int holdTicks, int waitTicks) {
        if (keyCode <= 0 || STEPS.size() >= MAX_STEPS) return false;
        STEPS.add(new Step(keyCode, clamp(holdTicks, 1, MAX_TICKS),
                clamp(waitTicks, 0, MAX_TICKS)));
        save();
        return true;
    }

    public static synchronized void removeStep(int index) {
        if (index < 0 || index >= STEPS.size()) return;
        STEPS.remove(index);
        if (stepIndex >= STEPS.size()) stepIndex = 0;
        save();
    }

    public static synchronized void clearSteps() {
        stop();
        STEPS.clear();
        save();
    }

    public static synchronized void toggleLoop() {
        loop = !loop;
        save();
    }

    public static synchronized void toggleEnabled(Minecraft client) {
        if (enabled) {
            stop();
            message(client, "Macro stopped.");
            return;
        }
        if (STEPS.isEmpty()) {
            message(client, "Macro is empty. Open its settings to add key steps.");
            return;
        }
        enabled = true;
        stepIndex = 0;
        waitUntilTick = client != null && client.level != null
                ? client.level.getGameTime() : 0L;
        message(client, "Macro started.");
    }

    public static synchronized void start(Minecraft client) {
        if (enabled) return;
        if (STEPS.isEmpty()) {
            message(client, "Macro is empty. Add at least one key step first.");
            return;
        }
        enabled = true;
        stepIndex = 0;
        waitUntilTick = client != null && client.level != null
                ? client.level.getGameTime() : 0L;
        message(client, "Macro started.");
    }

    public static synchronized void stop() {
        if (heldKey != null) {
            KeyMapping.set(heldKey, false);
            heldKey = null;
        }
        enabled = false;
        stepIndex = 0;
        releaseAtTick = 0L;
        waitUntilTick = 0L;
        delayAfterHeld = 0;
    }

    /** Called once at the end of each client tick. */
    public static synchronized void tick(Minecraft client) {
        if (!enabled) return;
        if (client == null || client.player == null || client.level == null
                || client.screen != null || client.player.isSpectator()) {
            stop();
            return;
        }

        long now = client.level.getGameTime();
        if (heldKey != null) {
            if (now < releaseAtTick) return;
            KeyMapping.set(heldKey, false);
            heldKey = null;
            waitUntilTick = now + delayAfterHeld;
            stepIndex++;
        }
        if (now < waitUntilTick) return;

        if (stepIndex >= STEPS.size()) {
            if (loop && !STEPS.isEmpty()) {
                stepIndex = 0;
            } else {
                stop();
                message(client, "Macro finished.");
                return;
            }
        }

        Step step = STEPS.get(stepIndex);
        InputConstants.Key key = InputConstants.Type.KEYSYM.getOrCreate(step.keyCode());
        // click() queues a normal one-shot Minecraft keybind action; set() also
        // supports controls that read their keybind as held (for the chosen duration).
        KeyMapping.set(key, true);
        KeyMapping.click(key);
        heldKey = key;
        releaseAtTick = now + step.holdTicks();
        delayAfterHeld = step.waitTicks();
    }

    public static int maxSteps() { return MAX_STEPS; }
    public static int maxTicks() { return MAX_TICKS; }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static void message(Minecraft client, String text) {
        if (client != null && client.player != null) {
            client.player.displayClientMessage(
                    net.minecraft.network.chat.Component.literal(text), true);
        }
    }

    private static synchronized void load() {
        if (!Files.exists(FILE)) return;
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(FILE)) {
            properties.load(input);
            loop = Boolean.parseBoolean(properties.getProperty("loop", "false"));
            int count = clamp(Integer.parseInt(properties.getProperty("stepCount", "0")),
                    0, MAX_STEPS);
            for (int i = 0; i < count; i++) {
                String value = properties.getProperty("step." + i, "");
                String[] parts = value.split(",", -1);
                if (parts.length != 3) continue;
                try {
                    int key = Integer.parseInt(parts[0]);
                    int hold = Integer.parseInt(parts[1]);
                    int wait = Integer.parseInt(parts[2]);
                    if (key > 0) {
                        STEPS.add(new Step(key, clamp(hold, 1, MAX_TICKS),
                                clamp(wait, 0, MAX_TICKS)));
                    }
                } catch (NumberFormatException ignored) {
                    // Skip only the malformed row and preserve the other saved steps.
                }
            }
        } catch (IOException | NumberFormatException exception) {
            System.err.println("[Shadow Client] Could not load Macro settings: "
                    + exception.getMessage());
        }
    }

    private static synchronized void save() {
        Properties properties = new Properties();
        properties.setProperty("loop", Boolean.toString(loop));
        properties.setProperty("stepCount", Integer.toString(STEPS.size()));
        for (int i = 0; i < STEPS.size(); i++) {
            Step step = STEPS.get(i);
            properties.setProperty("step." + i,
                    step.keyCode() + "," + step.holdTicks() + "," + step.waitTicks());
        }
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream output = Files.newOutputStream(FILE)) {
                properties.store(output, "Shadow Client custom Macro");
            }
        } catch (IOException exception) {
            System.err.println("[Shadow Client] Could not save Macro settings: "
                    + exception.getMessage());
        }
    }

    public record Step(int keyCode, int holdTicks, int waitTicks) {}
}
