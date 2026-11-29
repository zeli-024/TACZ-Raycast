package dev.zeli.taczraycast.config;

import dev.zeli.taczraycast.HitscanMode;

/** Live server values, read on every shot so an applied change counts from the next one. */
public final class RaycastSettings {
    private static volatile HitscanMode mode = HitscanMode.DIRECT;
    private static volatile boolean affectExplosives;
    private static volatile int maxRange;
    private static volatile float damageMultiplier = 1;
    private static volatile boolean lagCompensation = true;
    private static volatile int lagCompensationCapMs = 250;

    private RaycastSettings() {
    }

    public static HitscanMode mode() {
        return mode;
    }

    /** Whether explosive rounds resolve instantly too; off leaves them to TaCZ's normal flight. */
    public static boolean affectExplosives() {
        return affectExplosives;
    }

    /** Longest distance a hitscan bullet travels in blocks; 0 uses the bullet's own lifetime. */
    public static int maxRange() {
        return maxRange;
    }

    public static float damageMultiplier() {
        return damageMultiplier;
    }

    public static boolean lagCompensation() {
        return lagCompensation;
    }

    public static int lagCompensationCapMs() {
        return lagCompensationCapMs;
    }

    static void apply(HitscanMode newMode, boolean newAffectExplosives, int newMaxRange, int damagePercent, boolean newLagCompensation, int newLagCapMs) {
        mode = newMode;
        affectExplosives = newAffectExplosives;
        maxRange = Math.max(0, newMaxRange);
        damageMultiplier = Math.max(1, damagePercent) / 100F;
        lagCompensation = newLagCompensation;
        lagCompensationCapMs = Math.clamp(newLagCapMs, 50, 500);
    }
}
