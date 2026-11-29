package dev.zeli.taczraycast.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tacz.guns.entity.EntityKineticBullet;
import com.tacz.guns.item.ModernKineticGunScriptAPI;
import dev.zeli.taczraycast.server.HitscanShot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Below the default priority so this wrapper sits inside other mods' wrappers of the same call:
// each pellet is finished (spread, per-pellet data) before its flight is resolved.
@Mixin(value = ModernKineticGunScriptAPI.class, remap = false, priority = 900)
public abstract class GunShootMixin {
    @WrapOperation(
            method = "lambda$shootOnce$2",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z", remap = true)
    )
    private boolean taczraycast$resolveBullet(Level level, Entity entity, Operation<Boolean> spawn) {
        if (entity instanceof EntityKineticBullet bullet && HitscanShot.resolve(level, bullet)) {
            return true;
        }
        return spawn.call(level, entity);
    }
}
