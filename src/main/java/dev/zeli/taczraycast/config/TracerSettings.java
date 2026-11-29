package dev.zeli.taczraycast.config;

/** Live client values for drawing tracers and their lights. */
public final class TracerSettings {
    private static volatile boolean tracers = true;
    private static volatile float opacity = 1, length = 1;
    private static volatile boolean customColor;
    private static volatile int color = 0xFFD58A;
    private static volatile boolean lights = true;

    private TracerSettings() {
    }

    public static boolean tracers() {
        return tracers;
    }

    public static float opacity() {
        return opacity;
    }

    /** Multiplier on the streak's length. */
    public static float length() {
        return length;
    }

    /** The personal color as 0xRRGGBB, or -1 to use each ammo's own tracer color. */
    public static int color() {
        return customColor ? color : -1;
    }

    /** A LambDynamicLights flash where each shot leaves the gun. */
    public static boolean lights() {
        return lights;
    }

    static void apply(boolean newTracers, int opacityPercent, int lengthPercent, boolean newCustomColor, int newColor, boolean newLights) {
        tracers = newTracers;
        opacity = opacityPercent / 100F;
        length = lengthPercent / 100F;
        customColor = newCustomColor;
        color = newColor & 0xFFFFFF;
        lights = newLights;
    }
}
