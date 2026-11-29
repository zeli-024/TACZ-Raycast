package dev.zeli.taczraycast.server;

import dev.zeli.taczraycast.Diagnostics;
import dev.zeli.taczraycast.config.RaycastSettings;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Tests shots against targets where the shooter saw them: their recorded hitbox from the shooter's round trip plus
 * the client's smoothing ago. Damage still lands on the target as it is now. Server thread only.
 */
public final class LagCompensation {
    /** Ticks the client draws other entities behind their latest server position while smoothing their motion. */
    private static final int SMOOTHING_TICKS = 2;
    /** TaCZ raises standing players' boxes by this much; kept so rewound players match unrewound ones. */
    private static final double STANDING_EXTRA = 0.0625;
    private static final double[] PAST = new double[9];
    private static Entity rewound;
    private static double rewoundX, rewoundY, rewoundZ;

    private LagCompensation() {
    }

    /** The target's hitbox as the shooter saw it, or null to leave it to TaCZ. */
    public static AABB rewind(Entity target, Entity owner) {
        rewound = null;
        if (!RaycastSettings.lagCompensation() || !(owner instanceof ServerPlayer shooter) || !(target instanceof HitboxHistory history)) {
            return null;
        }
        int cap = RaycastSettings.lagCompensationCapMs() / 50;
        int ticks = Math.min(cap, Math.round(shooter.connection.latency() / 50F) + SMOOTHING_TICKS);
        if (!history.taczraycast$past(ticks, PAST)) {
            return null;
        }
        rewound = target;
        rewoundX = PAST[0];
        rewoundY = PAST[1];
        rewoundZ = PAST[2];
        AABB box = new AABB(PAST[3], PAST[4], PAST[5], PAST[6], PAST[7], PAST[8]);
        if (Diagnostics.on(Diagnostics.LAG)) {
            Diagnostics.log("rewound {} by {} ticks for {} (ping {} ms): past ({}, {}, {}), now {}", target, ticks, shooter.getName().getString(),
                    shooter.connection.latency(), rewoundX, rewoundY, rewoundZ, target.position());
        }
        return target instanceof Player && !target.isCrouching() ? box.expandTowards(0, STANDING_EXTRA, 0) : box;
    }

    /** The target's position for TaCZ's headshot check, matching the hitbox just handed out. */
    public static Vec3 position(Entity target, Vec3 current) {
        return target == rewound ? new Vec3(rewoundX, rewoundY, rewoundZ) : current;
    }

    /** Drops the last rewound target so it can't outlive its level. */
    public static void forget() {
        rewound = null;
    }
}
