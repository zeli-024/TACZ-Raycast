package dev.zeli.taczraycast.server;

import com.tacz.guns.entity.EntityKineticBullet;
import dev.zeli.taczraycast.Diagnostics;
import dev.zeli.taczraycast.HitscanMode;
import dev.zeli.taczraycast.config.RaycastSettings;
import dev.zeli.taczraycast.mixin.KineticBulletAccess;
import dev.zeli.taczraycast.network.TracerPayload;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Resolves a fired bullet's whole flight on the firing tick by running TaCZ's own bullet steps back to back.
 * The bullet never joins the world, so hits, pierce, explosions and other mods' per-step hooks behave as in
 * a normal flight while only a small tracer message is sent to players who can see the path. Server thread only.
 */
public final class HitscanShot {
    /** Hard ceiling on steps per bullet: one minute of flight. */
    private static final int MAX_STEPS = 1200;
    /** Players further than this from every point of a path don't receive its tracer. */
    private static final double TRACER_RANGE_SQUARED = 160 * 160;
    /** Start plus one point per step; reused for every bullet. */
    private static final double[] POINTS = new double[(MAX_STEPS + 2) * 3];
    private static int points;
    private static boolean flying;
    private static int step, impactStep;
    private static double impactX, impactY, impactZ;

    private HitscanShot() {
    }

    /** Returns true when the bullet was resolved here and must not be added to the world. */
    public static boolean resolve(Level level, EntityKineticBullet bullet) {
        if (!(level instanceof ServerLevel server)) {
            return false;
        }
        HitscanMode mode = RaycastSettings.mode();
        if (mode == HitscanMode.OFF) {
            return false;
        }
        KineticBulletAccess access = (KineticBulletAccess) bullet;
        if (access.taczraycast$isExplosive() && !RaycastSettings.affectExplosives()) {
            if (Diagnostics.on(Diagnostics.SHOTS)) {
                Diagnostics.log("explosive round left to TaCZ's normal flight");
            }
            return false;
        }
        if (mode == HitscanMode.DIRECT) {
            access.taczraycast$setGravity(0);
        }
        float damage = RaycastSettings.damageMultiplier();
        if (damage != 1) {
            bullet.setShotDamageMultiplier(access.taczraycast$damageMultiplier() * damage);
        }
        Entity owner = bullet.getOwner();
        float opacity = owner instanceof LivingEntity shooter ? TracerRule.opacity(shooter) : 1;
        float speed = (float) bullet.getDeltaMovement().length();
        fly(server, bullet, RaycastSettings.maxRange());
        if (opacity > 0 && points > 1) {
            send(server, bullet, mode, speed, opacity, owner);
        }
        return true;
    }

    /** Called from the bullet's hit handling; remembers where the last hit of the current flight landed. */
    public static void noteImpact(Vec3 at) {
        if (flying) {
            impactStep = step;
            impactX = at.x;
            impactY = at.y;
            impactZ = at.z;
        }
    }

    private static void fly(ServerLevel level, EntityKineticBullet bullet, int maxRange) {
        Vec3 start = bullet.position();
        double rangeSquared = maxRange > 0 ? (double) maxRange * maxRange : Double.POSITIVE_INFINITY;
        points = 0;
        record(start.x, start.y, start.z);
        impactStep = -1;
        flying = true;
        String stopped = "step cap";
        try {
            for (step = 0; step < MAX_STEPS && !bullet.isRemoved(); step++) {
                Vec3 next = bullet.position().add(bullet.getDeltaMovement());
                // Stop at unloaded chunks instead of loading them; a flying bullet would freeze there too.
                // Only the column counts: a step ending above or below the world still traces what it passes.
                boolean loaded = level.hasChunk(SectionPos.blockToSectionCoord(next.x), SectionPos.blockToSectionCoord(next.z));
                if (!loaded || next.distanceToSqr(start) > rangeSquared) {
                    stopped = loaded ? "max range" : "unloaded chunk";
                    break;
                }
                bullet.setOldPosAndRot();
                bullet.tickCount++;
                bullet.tick();
                // A hit removes the bullet but TaCZ still moves it past the impact; the path ends at the hit.
                if (bullet.isRemoved() && impactStep == step) {
                    record(impactX, impactY, impactZ);
                } else {
                    record(bullet.getX(), bullet.getY(), bullet.getZ());
                }
            }
        } finally {
            flying = false;
        }
        if (bullet.isRemoved()) {
            stopped = impactStep == step - 1 ? "hit" : "lifetime";
        } else {
            bullet.discard();
        }
        if (Diagnostics.on(Diagnostics.SHOTS)) {
            int end = (points - 1) * 3;
            Diagnostics.log("{} shot from {} with velocity {}: {} steps, ended at ({}, {}, {}), stopped by {}", RaycastSettings.mode(), start,
                    bullet.getDeltaMovement(), step, POINTS[end], POINTS[end + 1], POINTS[end + 2], stopped);
        }
    }

    private static void record(double x, double y, double z) {
        int i = points * 3;
        POINTS[i] = x;
        POINTS[i + 1] = y;
        POINTS[i + 2] = z;
        points++;
    }

    private static void send(ServerLevel level, EntityKineticBullet bullet, HitscanMode mode, float speed, float opacity, Entity owner) {
        float[] path = thin(mode == HitscanMode.DIRECT);
        float[] override = bullet.getTracerColorOverride().orElse(null);
        int color = override == null ? 0 : rgb(override);
        TracerPayload payload = new TracerPayload(POINTS[0], POINTS[1], POINTS[2], path, speed, opacity, override != null, color,
                bullet.getTracerSizeOverride(), bullet.getAmmoId(), owner == null ? -1 : owner.getId());
        for (ServerPlayer player : level.players()) {
            if (sees(player, path)) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }

    /** Offsets from the start, thinned to the wire limit; a straight path only needs its end. */
    private static float[] thin(boolean straight) {
        int last = points - 1;
        int kept = straight ? 1 : Math.min(last, TracerPayload.MAX_POINTS);
        float[] path = new float[kept * 3];
        for (int k = 0; k < kept; k++) {
            // Evenly spaced through the recorded points, always ending on the last one.
            int source = (int) ((long) last * (k + 1) / kept) * 3;
            path[k * 3] = (float) (POINTS[source] - POINTS[0]);
            path[k * 3 + 1] = (float) (POINTS[source + 1] - POINTS[1]);
            path[k * 3 + 2] = (float) (POINTS[source + 2] - POINTS[2]);
        }
        return path;
    }

    private static boolean sees(ServerPlayer player, float[] path) {
        double px = player.getX() - POINTS[0], py = player.getY() - POINTS[1], pz = player.getZ() - POINTS[2];
        if (px * px + py * py + pz * pz <= TRACER_RANGE_SQUARED) {
            return true;
        }
        for (int i = 0; i < path.length; i += 3) {
            double dx = px - path[i], dy = py - path[i + 1], dz = pz - path[i + 2];
            if (dx * dx + dy * dy + dz * dz <= TRACER_RANGE_SQUARED) {
                return true;
            }
        }
        return false;
    }

    private static int rgb(float[] color) {
        int r = Math.round(Math.clamp(color[0], 0, 1) * 255), g = Math.round(Math.clamp(color[1], 0, 1) * 255), b = Math.round(Math.clamp(color[2], 0, 1) * 255);
        return r << 16 | g << 8 | b;
    }
}
