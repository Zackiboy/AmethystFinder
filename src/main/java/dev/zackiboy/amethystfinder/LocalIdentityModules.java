package dev.zackiboy.amethystfinder;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerSkin;

/** Client-local display name and skin overrides. These never alter the authenticated profile. */
public final class LocalIdentityModules {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("shadow-client-identity.properties");
    private static String nickname = "";
    private static String skinSource = "";

    static { load(); }
    private LocalIdentityModules() {}

    public static synchronized String getNickname() { return nickname; }
    public static synchronized String getSkinSource() { return skinSource; }
    public static synchronized boolean hasNickname() { return !nickname.isBlank(); }
    public static synchronized boolean hasSkinSource() { return !skinSource.isBlank(); }

    public static synchronized boolean setNickname(String value) {
        String next = value == null ? "" : value.trim();
        if (!next.isEmpty() && !next.matches("[A-Za-z0-9_]{1,16}")) return false;
        nickname = next;
        save();
        return true;
    }

    public static synchronized boolean setSkinSource(String value) {
        String next = value == null ? "" : value.trim();
        if (!next.isEmpty() && !next.matches("[A-Za-z0-9_]{1,16}")) return false;
        skinSource = next;
        save();
        return true;
    }

    public static synchronized void reset() {
        nickname = "";
        skinSource = "";
        save();
    }

    /** Returns another currently tracked player's skin for the local player only. */
    public static PlayerSkin findSkinOverride(AbstractClientPlayer localPlayer) {
        String wanted;
        synchronized (LocalIdentityModules.class) {
            wanted = skinSource;
        }
        if (wanted.isBlank()) return null;

        Minecraft client = Minecraft.getInstance();
        if (client.level == null) return null;
        for (Player candidate : client.level.players()) {
            if (candidate == localPlayer || !(candidate instanceof AbstractClientPlayer other)) continue;
            if (other.getName().getString().equalsIgnoreCase(wanted)) {
                return other.getSkin();
            }
        }
        return null;
    }

    public static boolean isSkinSourceOnline(Minecraft client) {
        String wanted = getSkinSource();
        if (wanted.isBlank() || client.level == null) return false;
        for (Player candidate : client.level.players()) {
            if (candidate != client.player
                    && candidate.getName().getString().equalsIgnoreCase(wanted)) return true;
        }
        return false;
    }

    private static synchronized void load() {
        if (!Files.exists(FILE)) return;
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(FILE)) {
            properties.load(input);
            nickname = properties.getProperty("nickname", "").trim();
            skinSource = properties.getProperty("skinSource", "").trim();
            if (!nickname.matches("[A-Za-z0-9_]{0,16}")) nickname = "";
            if (!skinSource.matches("[A-Za-z0-9_]{0,16}")) skinSource = "";
        } catch (IOException exception) {
            System.err.println("[Shadow Client] Could not load identity settings: " + exception.getMessage());
        }
    }

    private static synchronized void save() {
        Properties properties = new Properties();
        properties.setProperty("nickname", nickname);
        properties.setProperty("skinSource", skinSource);
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream output = Files.newOutputStream(FILE)) {
                properties.store(output, "Shadow Client local identity settings");
            }
        } catch (IOException exception) {
            System.err.println("[Shadow Client] Could not save identity settings: " + exception.getMessage());
        }
    }
}
