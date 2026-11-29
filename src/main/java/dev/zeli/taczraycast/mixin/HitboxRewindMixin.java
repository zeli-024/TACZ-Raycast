package dev.zeli.taczraycast.mixin;

import com.tacz.guns.util.HitboxHelper;
import dev.zeli.taczraycast.server.LagCompensation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** With lag compensation on, living targets use their recorded past hitbox instead of TaCZ's estimate. */
@Mixin(value = HitboxHelper.class, remap = false)
public abstract class HitboxRewindMixin {
    @Inject(method = "getFixedBoundingBox", at = @At("HEAD"), cancellable = true)
    private static void taczraycast$rewind(Entity entity, Entity owner, CallbackInfoReturnable<AABB> cir) {
        AABB past = LagCompensation.rewind(entity, owner);
        if (past != null) {
            cir.setReturnValue(past);
        }
    }
}
