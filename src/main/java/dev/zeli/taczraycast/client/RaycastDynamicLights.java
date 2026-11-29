package dev.zeli.taczraycast.client;

import dev.lambdaurora.lambdynlights.api.DynamicLightsContext;
import dev.lambdaurora.lambdynlights.api.DynamicLightsInitializer;
import dev.lambdaurora.lambdynlights.api.behavior.DynamicLightBehavior;
import dev.lambdaurora.lambdynlights.api.behavior.DynamicLightBehaviorManager;
import dev.lambdaurora.lambdynlights.api.item.ItemLightSourceManager;
import net.minecraft.core.BlockPos;

/** LambDynamicLights entrypoint; only ever loaded by LambDynamicLights itself. */
public final class RaycastDynamicLights implements DynamicLightsInitializer {
    @Override
    public void onInitializeDynamicLights(DynamicLightsContext context) {
        DynamicLightBehaviorManager manager = context.dynamicLightBehaviorManager();
        MuzzleLights.install((x, y, z, level, onStop) -> {
            PointLight light = new PointLight(manager, x, y, z, level, onStop);
            manager.add(light);
            return light;
        });
    }

    /** Required by the interface; item light sources are not used. */
    @SuppressWarnings("removal")
    @Override
    public void onInitializeDynamicLights(ItemLightSourceManager items) {
    }

    /** A light that stays where it was lit; it needs one lighting update when it appears. */
    private static final class PointLight implements DynamicLightBehavior, MuzzleLights.Light {
        private final DynamicLightBehaviorManager manager;
        private final double x, y, z;
        private final int level;
        private final Runnable onStop;
        private volatile boolean removed;
        private boolean lit;

        PointLight(DynamicLightBehaviorManager manager, double x, double y, double z, int level, Runnable onStop) {
            this.manager = manager;
            this.x = x;
            this.y = y;
            this.z = z;
            this.level = level;
            this.onStop = onStop;
        }

        @Override
        public void stop() {
            if (removed) {
                return;
            }
            removed = true;
            onStop.run();
            manager.remove(this);
        }

        @Override
        public double lightAtPos(BlockPos pos, double falloffRatio) {
            double dx = pos.getX() + .5 - x, dy = pos.getY() + .5 - y, dz = pos.getZ() + .5 - z;
            return level - Math.sqrt(dx * dx + dy * dy + dz * dz) * falloffRatio;
        }

        @Override
        public BoundingBox getBoundingBox() {
            int bx = (int) Math.floor(x), by = (int) Math.floor(y), bz = (int) Math.floor(z);
            return new BoundingBox(bx - level, by - level, bz - level, bx + level, by + level, bz + level);
        }

        @Override
        public boolean hasChanged() {
            if (lit) {
                return false;
            }
            lit = true;
            return true;
        }

        @Override
        public boolean isRemoved() {
            return removed;
        }
    }
}
