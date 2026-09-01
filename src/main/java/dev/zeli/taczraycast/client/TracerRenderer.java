package dev.zeli.taczraycast.client;

import dev.zeli.taczraycast.RaycastHitEntry;
import dev.zeli.taczraycast.config.RaycastConfig;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class TracerRenderer {
    private TracerRenderer() {
    }

    public static boolean render(Entity bullet, Vec3 start, Vec3 direction, BlockHitResult blockHit,
                                 List<RaycastHitEntry> entityHits, int pierce, boolean explosion) {
        Level level = bullet.level();
        if (!level.isClientSide()) {
            return false;
        }
        if (!RaycastConfig.ENABLE_TRACERS.get()) {
            return true;
        }
        if (Math.random() > RaycastConfig.TRACER_CHANCE.get()) {
            return true;
        }

        double tracerDistance = 512.0;
        double blockDistance = 512.0;
        if (blockHit != null && blockHit.getType() != HitResult.Type.MISS) {
            tracerDistance = blockDistance = start.distanceTo(blockHit.getLocation());
        }

        int piercesRemaining = pierce;
        if (entityHits != null) {
            for (RaycastHitEntry entry : entityHits) {
                if (entry.distance() > blockDistance) {
                    break;
                }
                if (piercesRemaining <= 1 || explosion) {
                    tracerDistance = entry.distance();
                    break;
                }
                --piercesRemaining;
            }
        }

        TracerRendererClient.doRender(start, direction, tracerDistance);
        return true;
    }
}
