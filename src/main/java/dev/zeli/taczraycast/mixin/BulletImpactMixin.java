package dev.zeli.taczraycast.mixin;

import com.tacz.guns.entity.EntityKineticBullet;
import com.tacz.guns.util.TacHitResult;
import dev.zeli.taczraycast.Diagnostics;
import dev.zeli.taczraycast.server.HitscanShot;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells a hitscan flight where its hits land, so its tracer ends on the impact rather than past it. */
@Mixin(value = EntityKineticBullet.class, remap = false)
public abstract class BulletImpactMixin {
    @Inject(method = "onHitEntity", at = @At("HEAD"))
    private void taczraycast$noteEntityHit(TacHitResult result, Vec3 start, Vec3 end, CallbackInfo ci) {
        HitscanShot.noteImpact(result.getLocation());
        if (Diagnostics.on(Diagnostics.HITS)) {
            Diagnostics.log("hit {} at {}, headshot {}", result.getEntity(), result.getLocation(), result.isHeadshot());
        }
    }

    // TaCZ calls this at the end of every step, misses included; only real block hits count.
    @Inject(method = "onHitBlock", at = @At("HEAD"))
    private void taczraycast$noteBlockHit(BlockHitResult result, Vec3 start, Vec3 end, CallbackInfo ci) {
        if (result.getType() != HitResult.Type.MISS) {
            HitscanShot.noteImpact(result.getLocation());
            if (Diagnostics.on(Diagnostics.HITS)) {
                Diagnostics.log("hit block {} at {}", result.getBlockPos(), result.getLocation());
            }
        }
    }
}
