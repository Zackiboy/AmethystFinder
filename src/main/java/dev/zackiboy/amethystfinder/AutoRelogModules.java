package dev.zackiboy.amethystfinder;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

/** Reconnects after unexpected disconnects using Minecraft's normal authenticated connection flow. */
public final class AutoRelogModules {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("shadow-client-auto-relog.properties");
    private static boolean enabled;
    private static String targetAddress = "";
    private static int delaySeconds = 5;
    private static int maxAttempts = 5;
    private static String lastServerAddress = "";
    private static String lastServerName = "Last server";
    private static boolean disconnectSessionActive;
    private static long nextAttemptAt;
    private static int attemptsMade;

    static { load(); }
    private AutoRelogModules() {}

    public static synchronized boolean isEnabled() { return enabled; }
    public static synchronized void setEnabled(boolean value) {
        enabled = value;
        if (!enabled) resetSession();
        save();
    }
    public static synchronized String getTargetAddress() { return targetAddress; }
    public static synchronized void setTargetAddress(String value) {
        targetAddress = value == null ? "" : value.trim();
        save();
    }
    public static synchronized int getDelaySeconds() { return delaySeconds; }
    public static synchronized void setDelaySeconds(int value) {
        delaySeconds = Math.max(2, Math.min(120, value));
        save();
    }
    public static synchronized int getMaxAttempts() { return maxAttempts; }
    public static synchronized void setMaxAttempts(int value) {
        maxAttempts = Math.max(1, Math.min(20, value));
        save();
    }
    public static synchronized int getAttemptsMade() { return attemptsMade; }
    public static synchronized String getLastServerAddress() { return lastServerAddress; }

    public static void tick(Minecraft client) {
        if (client == null) return;

        if (client.level != null && client.player != null) {
            ServerData current = client.getCurrentServer();
            if (current != null && current.ip != null && !current.ip.isBlank()) {
                synchronized (AutoRelogModules.class) {
                    lastServerAddress = current.ip;
                    lastServerName = current.name == null || current.name.isBlank()
                            ? "Last server" : current.name;
                }
            }
            synchronized (AutoRelogModules.class) {
                resetSession();
            }
            return;
        }

        if (!(client.screen instanceof DisconnectedScreen disconnected)) {
            synchronized (AutoRelogModules.class) {
                if (disconnectSessionActive && client.screen != null
                        && !(client.screen instanceof ConnectScreen)) {
                    resetSession();
                }
            }
            return;
        }

        String address;
        String name;
        int delay;
        int limit;
        synchronized (AutoRelogModules.class) {
            if (!enabled) return;
            if (!disconnectSessionActive) {
                disconnectSessionActive = true;
                attemptsMade = 0;
                nextAttemptAt = System.currentTimeMillis() + delaySeconds * 1000L;
            }

            String reason = disconnected.getNarrationMessage().getString().toLowerCase(Locale.ROOT);
            if (containsServerRestriction(reason)) {
                resetSession();
                return;
            }

            if (attemptsMade >= maxAttempts || System.currentTimeMillis() < nextAttemptAt) return;

            address = targetAddress.isBlank() ? lastServerAddress : targetAddress;
            name = targetAddress.isBlank() ? lastServerName : "Auto Relog Target";
            delay = delaySeconds;
            limit = maxAttempts;
            if (address.isBlank() || !ServerAddress.isValidAddress(address)) {
                resetSession();
                return;
            }
            attemptsMade++;
            nextAttemptAt = System.currentTimeMillis() + delay * 1000L;
        }

        ServerData server = new ServerData(name, address, ServerData.Type.OTHER);
        ConnectScreen.startConnecting(disconnected, client, ServerAddress.parseString(address),
                server, false, null);
    }

    private static boolean containsServerRestriction(String message) {
        return message.contains("banned") || message.contains("ban ")
                || message.contains("whitelist") || message.contains("blacklist")
                || message.contains("not permitted") || message.contains("not allowed");
    }

    private static synchronized void resetSession() {
        disconnectSessionActive = false;
        attemptsMade = 0;
        nextAttemptAt = 0L;
    }

    private static synchronized void load() {
        if (!Files.exists(FILE)) return;
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(FILE)) {
            properties.load(input);
            enabled = Boolean.parseBoolean(properties.getProperty("enabled", "false"));
            targetAddress = properties.getProperty("targetAddress", "").trim();
            delaySeconds = Math.max(2, Math.min(120,
                    Integer.parseInt(properties.getProperty("delaySeconds", "5"))));
            maxAttempts = Math.max(1, Math.min(20,
                    Integer.parseInt(properties.getProperty("maxAttempts", "5"))));
        } catch (IOException | NumberFormatException exception) {
            System.err.println("[Shadow Client] Could not load Auto Relog settings: " + exception.getMessage());
        }
    }

    private static synchronized void save() {
        Properties properties = new Properties();
        properties.setProperty("enabled", Boolean.toString(enabled));
        properties.setProperty("targetAddress", targetAddress);
        properties.setProperty("delaySeconds", Integer.toString(delaySeconds));
        properties.setProperty("maxAttempts", Integer.toString(maxAttempts));
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream output = Files.newOutputStream(FILE)) {
                properties.store(output, "Shadow Client Auto Relog settings");
            }
        } catch (IOException exception) {
            System.err.println("[Shadow Client] Could not save Auto Relog settings: " + exception.getMessage());
        }
    }
}
