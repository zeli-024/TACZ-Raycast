package dev.zeli.taczraycast.mixin;

import dev.zeli.taczraycast.config.RaycastSettings;
import dev.zeli.taczraycast.server.HitboxHistory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingHistoryMixin implements HitboxHistory {
    @Unique
    private static final int FIELDS = 9;
    /** Allocated on the first record, so nothing is kept while lag compensation is off. */
    @Unique
    private double[] taczraycast$history;
    @Unique
    private int taczraycast$next, taczraycast$count;
    @Unique
    private long taczraycast$lastTick = Long.MIN_VALUE;

    @Inject(method = "tick", at = @At("TAIL"))
    private void taczraycast$tick(CallbackInfo ci) {
        if (RaycastSettings.lagCompensation() && !((LivingEntity) (Object) this).level().isClientSide()) {
            taczraycast$record();
        }
    }

    @Override
    public void taczraycast$record() {
        if (taczraycast$history == null) {
            taczraycast$history = new double[TICKS * FIELDS];
        }
        LivingEntity self = (LivingEntity) (Object) this;
        long tick = self.level().getGameTime();
        // A gap (lag compensation was off, or the entity wasn't ticking) makes older entries stale.
        if (tick - taczraycast$lastTick > 1) {
            taczraycast$count = 0;
        }
        taczraycast$lastTick = tick;
        AABB box = self.getBoundingBox();
        int i = taczraycast$next * FIELDS;
        double[] h = taczraycast$history;
        h[i] = self.getX();
        h[i + 1] = self.getY();
        h[i + 2] = self.getZ();
        h[i + 3] = box.minX;
        h[i + 4] = box.minY;
        h[i + 5] = box.minZ;
        h[i + 6] = box.maxX;
        h[i + 7] = box.maxY;
        h[i + 8] = box.maxZ;
        taczraycast$next = (taczraycast$next + 1) % TICKS;
        taczraycast$count = Math.min(TICKS, taczraycast$count + 1);
    }

    @Override
    public boolean taczraycast$past(int ticksBack, double[] out) {
        if (taczraycast$count == 0) {
            return false;
        }
        int back = Math.clamp(ticksBack, 0, taczraycast$count - 1);
        int slot = Math.floorMod(taczraycast$next - 1 - back, TICKS);
        System.arraycopy(taczraycast$history, slot * FIELDS, out, 0, FIELDS);
        return true;
    }
}
