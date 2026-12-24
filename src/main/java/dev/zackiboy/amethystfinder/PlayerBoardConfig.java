package dev.zackiboy.amethystfinder;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;

/** Persists the names shown in the local Player Board. */
public final class PlayerBoardConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("shadow-client-board.properties");
    private static final int MAX_PLAYERS = 50;
    private static final List<String> PLAYERS = new ArrayList<>();

    static {
        load();
    }

    private PlayerBoardConfig() {}

    public static synchronized List<String> getPlayers() {
        return List.copyOf(PLAYERS);
    }

    public static synchronized boolean addPlayer(String value) {
        if (value == null) return false;
        String name = value.trim();
        if (!name.matches("[A-Za-z0-9_]{1,16}") || PLAYERS.size() >= MAX_PLAYERS) {
            return false;
        }
        String normalized = name.toLowerCase(Locale.ROOT);
        if (PLAYERS.stream().anyMatch(existing ->
                existing.toLowerCase(Locale.ROOT).equals(normalized))) {
            return false;
        }
        PLAYERS.add(name);
        save();
        return true;
    }

    public static synchronized void removePlayer(String name) {
        PLAYERS.removeIf(existing -> existing.equalsIgnoreCase(name));
        save();
    }

    private static synchronized void load() {
        if (!Files.exists(FILE)) return;
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(FILE)) {
            properties.load(input);
            int count = Math.min(MAX_PLAYERS,
                    Math.max(0, Integer.parseInt(properties.getProperty("count", "0"))));
            for (int i = 0; i < count; i++) {
                String name = properties.getProperty("player." + i, "");
                if (name.matches("[A-Za-z0-9_]{1,16}")
                        && PLAYERS.stream().noneMatch(existing ->
                                existing.equalsIgnoreCase(name))) {
                    PLAYERS.add(name);
                }
            }
        } catch (IOException | NumberFormatException exception) {
            System.err.println("[Shadow Client] Could not load Player Board: "
                    + exception.getMessage());
        }
    }

    private static synchronized void save() {
        Properties properties = new Properties();
        properties.setProperty("count", Integer.toString(PLAYERS.size()));
        for (int i = 0; i < PLAYERS.size(); i++) {
            properties.setProperty("player." + i, PLAYERS.get(i));
        }
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream output = Files.newOutputStream(FILE)) {
                properties.store(output, "Shadow Client Player Board");
            }
        } catch (IOException exception) {
            System.err.println("[Shadow Client] Could not save Player Board: "
                    + exception.getMessage());
        }
    }
}
