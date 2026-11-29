package dev.zeli.taczraycast.mixin;

import com.tacz.guns.entity.EntityKineticBullet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = EntityKineticBullet.class, remap = false)
public interface KineticBulletAccess {
    @Accessor("gravity")
    void taczraycast$setGravity(float gravity);

    @Accessor("explosion")
    boolean taczraycast$isExplosive();

    @Accessor("shotDamageMultiplier")
    float taczraycast$damageMultiplier();
}
