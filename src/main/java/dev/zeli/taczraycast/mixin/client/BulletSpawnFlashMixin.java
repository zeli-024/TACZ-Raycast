package dev.zeli.taczraycast.mixin.client;

import com.tacz.guns.entity.EntityKineticBullet;
import dev.zeli.taczraycast.client.Tracers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** TaCZ's own flying bullets give the same muzzle flash as hitscan shots, once, on their first tick. */
@Mixin(value = EntityKineticBullet.class, remap = false)
public abstract class BulletSpawnFlashMixin {
    @Inject(method = "tick", at = @At("TAIL"), remap = true)
    private void taczraycast$spawnFlash(CallbackInfo ci) {
        EntityKineticBullet bullet = (EntityKineticBullet) (Object) this;
        if (bullet.tickCount == 1 && bullet.level().isClientSide()) {
            Tracers.spawned(bullet);
        }
    }
}
