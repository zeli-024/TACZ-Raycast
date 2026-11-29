package dev.zeli.taczraycast.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tacz.guns.util.EntityUtil;
import dev.zeli.taczraycast.server.LagCompensation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keeps TaCZ's headshot check on the same past position as a rewound hitbox. */
@Mixin(value = EntityUtil.class, remap = false)
public abstract class HitPositionMixin {
    @WrapOperation(
            method = "getHitResult",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;position()Lnet/minecraft/world/phys/Vec3;", remap = true)
    )
    private static Vec3 taczraycast$pastPosition(Entity entity, Operation<Vec3> original) {
        return LagCompensation.position(entity, original.call(entity));
    }
}
