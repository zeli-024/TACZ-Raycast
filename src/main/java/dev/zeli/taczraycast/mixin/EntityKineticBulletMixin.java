package dev.zeli.taczraycast.mixin;

import com.tacz.guns.entity.EntityKineticBullet;
import com.tacz.guns.util.HitboxHelper;
import com.tacz.guns.util.TacHitResult;
import com.tacz.guns.util.block.BlockRayTrace;
import dev.zeli.taczraycast.RaycastHitEntry;
import dev.zeli.taczraycast.client.TracerRenderer;
import dev.zeli.taczraycast.config.RaycastConfig;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = EntityKineticBullet.class, remap = false)
public abstract class EntityKineticBulletMixin extends Projectile {
    @Shadow private int life;
    @Shadow private float speed;
    @Shadow private boolean explosion;
    @Shadow private int pierce;
    @Shadow private float gravity;
    @Shadow private Vec3 startPos;
    @Shadow private float shotDamageMultiplier;

    @Unique private boolean raycast$processed;

    @Shadow
    protected abstract void onHitEntity(TacHitResult hitResult, Vec3 start, Vec3 hitPosition);

    @Shadow
    protected abstract void onHitBlock(BlockHitResult hitResult, Vec3 start, Vec3 hitPosition);

    protected EntityKineticBulletMixin(EntityType<? extends Projectile> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "onBulletTick", at = @At("HEAD"), cancellable = true)
    private void raycast$onBulletTick(CallbackInfo ci) {
        if (raycast$processed) {
            discard();
            ci.cancel();
            return;
        }
        if (!RaycastConfig.ENABLED.get()) {
            return;
        }
        if (explosion && RaycastConfig.SKIP_EXPLOSIVE.get()) {
            return;
        }

        raycast$processed = true;
        shotDamageMultiplier *= RaycastConfig.DAMAGE_MULTIPLIER.get().floatValue();

        Vec3 currentPos = position();
        if (startPos == null) {
            startPos = currentPos;
        }

        Vec3 velocity = getDeltaMovement();
        if (velocity.lengthSqr() < 1.0E-7) {
            discard();
            ci.cancel();
            return;
        }

        Vec3 direction = velocity.normalize();
        int configuredRange = RaycastConfig.MAX_RAYCAST_DISTANCE.get();
        double maxRange;
        if (configuredRange > 0) {
            maxRange = configuredRange;
        } else {
            maxRange = (double) life * velocity.length();
            maxRange = Math.min(maxRange, 512.0);
        }

        Vec3 endPos = currentPos.add(direction.scale(maxRange));
        BlockHitResult blockHit = BlockRayTrace.rayTraceBlocks(
                level(),
                new ClipContext(currentPos, endPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)
        );

        double scanRange = maxRange;
        if (blockHit.getType() != HitResult.Type.MISS) {
            scanRange = currentPos.distanceTo(blockHit.getLocation());
            endPos = blockHit.getLocation();
        }

        Vec3 scanEnd = currentPos.add(direction.scale(scanRange));
        AABB scanBox = getBoundingBox()
                .expandTowards(velocity.scale(scanRange / velocity.length()))
                .inflate(1.0);
        ArrayList<RaycastHitEntry> entityHits = new ArrayList<>();
        Entity owner = getOwner();

        for (Entity entity : level().getEntities(
                this,
                scanBox,
                candidate -> !candidate.isSpectator()
                        && candidate.isAlive()
                        && candidate.isPickable()
        )) {
            if (entity.equals(owner) || entity instanceof Projectile) {
                continue;
            }

            AABB entityBox = HitboxHelper.getFixedBoundingBox(entity, owner);
            Optional<Vec3> hit = entityBox.clip(currentPos, scanEnd);
            if (hit.isEmpty()) {
                continue;
            }

            Vec3 hitPos = hit.get();
            double distance = currentPos.distanceTo(hitPos);
            boolean headshot = raycast$isHeadshot(entity, hitPos);
            EntityKineticBullet.EntityResult result = new EntityKineticBullet.EntityResult(entity, hitPos, headshot);
            entityHits.add(new RaycastHitEntry(new TacHitResult(result), distance));
        }

        entityHits.sort(Comparator.comparingDouble(RaycastHitEntry::distance));
        int piercesRemaining = pierce;

        if (TracerRenderer.render(this, currentPos, direction, blockHit, entityHits, piercesRemaining, explosion)) {
            ci.cancel();
            return;
        }

        for (RaycastHitEntry entry : entityHits) {
            if (blockHit.getType() != HitResult.Type.MISS) {
                double blockDistance = currentPos.distanceTo(blockHit.getLocation());
                if (entry.distance() > blockDistance) {
                    break;
                }
            }

            onHitEntity(entry.hitResult(), currentPos, entry.hitResult().getLocation());
            if (piercesRemaining <= 0) {
                discard();
                ci.cancel();
                return;
            }
            --piercesRemaining;
        }

        if (blockHit.getType() != HitResult.Type.MISS) {
            onHitBlock(blockHit, currentPos, blockHit.getLocation());
        }

        discard();
        ci.cancel();
    }

    @Unique
    private boolean raycast$isHeadshot(Entity entity, Vec3 hitPosition) {
        if (!(entity instanceof LivingEntity)) {
            return false;
        }
        double relativeY = hitPosition.y - entity.getY();
        double eyeHeight = entity.getEyeHeight();
        return relativeY >= eyeHeight - 0.25 && relativeY <= eyeHeight + 0.25;
    }
}
