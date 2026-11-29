package dev.zeli.taczraycast.server;

import dev.zeli.taczraycast.MuzzleRule;
import net.minecraft.world.entity.LivingEntity;

/** How visible a shot's tracer is. One answer per shot, shared by its pellets. */
public final class TracerRule {
    private static LivingEntity lastShooter;
    private static long lastTick = Long.MIN_VALUE;
    private static float lastOpacity;

    private TracerRule() {
    }

    /** 0 hides the tracer, 1 is fully visible. */
    static float opacity(LivingEntity shooter) {
        long tick = shooter.level().getGameTime();
        if (shooter != lastShooter || tick != lastTick) {
            lastShooter = shooter;
            lastTick = tick;
            lastOpacity = MuzzleRule.opacity(shooter.getMainHandItem());
        }
        return lastOpacity;
    }

    /** Drops the remembered shooter so it can't outlive its level. */
    public static void forget() {
        lastShooter = null;
        lastTick = Long.MIN_VALUE;
    }
}
