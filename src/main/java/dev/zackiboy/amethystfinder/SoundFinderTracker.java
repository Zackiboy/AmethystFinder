package dev.zackiboy.amethystfinder;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.client.sounds.WeighedSoundEvents;

/**
 * Remembers only spatial sound events that Minecraft plays on this client.
 * It does not inspect packets, request chunks, or query unloaded world data.
 */
public final class SoundFinderTracker {
    private static final int MAX_EVENTS = 32;
    // Configurable lifetime is read from SoundFinderConfig when markers are pruned.
    private static final ArrayDeque<SoundMarker> RECENT = new ArrayDeque<>();

    private SoundFinderTracker() {
    }

    /** SoundManager listener callback, invoked for sounds actually played by the client. */
    public static void onSoundPlayed(SoundInstance sound, WeighedSoundEvents soundSet, float range) {
        Minecraft client = Minecraft.getInstance();
        if (!SoundFinderConfig.isModuleEnabled()
                || client.level == null || client.player == null || sound.isRelative()) {
            return;
        }

        String soundId = sound.getIdentifier().toString();
        if (!SoundFinderConfig.isEnabled(soundId)) {
            return;
        }

        BlockPos position = BlockPos.containing(sound.getX(), sound.getY(), sound.getZ());
        long now = System.currentTimeMillis();

        synchronized (RECENT) {
            prune(now);
            RECENT.addFirst(new SoundMarker(soundId, position, now, range));
            while (RECENT.size() > MAX_EVENTS) {
                RECENT.removeLast();
            }
        }
    }

    public static List<SoundMarker> getRecentMarkers() {
        if (!SoundFinderConfig.isModuleEnabled()) return List.of();
        synchronized (RECENT) {
            prune(System.currentTimeMillis());
            return List.copyOf(RECENT);
        }
    }

    public static void clear() {
        synchronized (RECENT) {
            RECENT.clear();
        }
    }

    private static void prune(long now) {
        RECENT.removeIf(marker -> now - marker.heardAtMillis() > SoundFinderConfig.getMarkerLifetimeMillis());
    }

    public record SoundMarker(String soundId, BlockPos position, long heardAtMillis, float audibleRange) {
        public int chunkX() {
            return position.getX() >> 4;
        }

        public int chunkZ() {
            return position.getZ() >> 4;
        }
    }
}
