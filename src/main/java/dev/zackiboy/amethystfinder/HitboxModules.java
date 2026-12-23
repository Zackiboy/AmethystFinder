package dev.zackiboy.amethystfinder;

/** Client-side player hitbox expansion setting. */
public final class HitboxModules {
    private static final float[] SIZES = {0.10F, 0.20F, 0.30F, 0.45F};
    private static boolean enabled;
    private static int sizeIndex = 1;

    private HitboxModules() {}

    public static boolean isEnabled() { return enabled; }
    public static void toggle() { enabled = !enabled; }
    public static float getExpansion() { return SIZES[sizeIndex]; }

    public static void cycleSize() {
        sizeIndex = (sizeIndex + 1) % SIZES.length;
    }
}
