package dev.zeli.taczraycast.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.client.renderer.item.GunItemRendererWrapper;
import com.tacz.guns.client.resource.index.ClientAmmoIndex;
import com.tacz.guns.client.util.FirstPersonRenderMath;
import com.tacz.guns.entity.EntityKineticBullet;
import dev.zeli.taczraycast.Diagnostics;
import dev.zeli.taczraycast.MuzzleRule;
import dev.zeli.taczraycast.TaczRaycast;
import dev.zeli.taczraycast.config.TracerSettings;
import dev.zeli.taczraycast.network.TracerPayload;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3f;

/** Spark Debris tracers that fly a resolved shot's path at the bullet's speed, and muzzle flashes. Client thread only. */
@EventBusSubscriber(modid = TaczRaycast.MOD_ID, value = Dist.CLIENT)
public final class Tracers {
    /** Tracers alive at once; the oldest give way when a burst exceeds it. */
    private static final int MAX_ACTIVE = 256;
    /** A flash's brightness; kept below torch light. */
    private static final int MUZZLE_LIGHT = 10;
    /** Ticks a flash stays lit. */
    private static final int FLASH_TICKS = 2;
    /** How far ahead of the shooter's eye a flash sits: where the bullet leaves the gun. */
    private static final double MUZZLE_AHEAD = 1;
    /** Tracers this far from the eye aren't drawn. */
    private static final double DRAW_RANGE_SQUARED = 192 * 192;
    /** Used when the ammo has no tracer colour of its own. */
    private static final int FALLBACK_COLOR = 0xFFD58A;
    private static final RandomSource RANDOM = RandomSource.create();
    private static final ArrayList<Tracer> ACTIVE = new ArrayList<>(64);
    private static final ArrayList<Flash> FLASHES = new ArrayList<>(8);
    private static int ticks;
    private static int lastMuzzleShooter = Integer.MIN_VALUE, lastMuzzleTick = -1;

    private Tracers() {
    }

    public static void receive(TracerPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || payload.path().length < 3) {
            return;
        }
        // One muzzle flash per shooter per tick, however many pellets the shot had.
        float[] path = payload.path();
        muzzleFlash(payload.shooterId(), payload.x(), payload.y(), payload.z(), path[0], path[1], path[2], payload.opacity());
        if (Diagnostics.on(Diagnostics.TRACERS)) {
            Diagnostics.log("tracer from shooter {} at ({}, {}, {}): {} points, speed {}, opacity {}, drawn {}", payload.shooterId(),
                    payload.x(), payload.y(), payload.z(), payload.path().length / 3, payload.speed(), payload.opacity(), TracerSettings.tracers());
        }
        if (!TracerSettings.tracers()) {
            return;
        }
        if (ACTIVE.size() >= MAX_ACTIVE) {
            ACTIVE.removeFirst();
            if (Diagnostics.on(Diagnostics.TRACERS)) {
                Diagnostics.log("tracer cap {} reached; the oldest was dropped", MAX_ACTIVE);
            }
        }
        ACTIVE.add(new Tracer(payload, mc));
    }

    /** One of TaCZ's own bullets appeared, when hitscan is off or for explosive rounds: the same flash where it leaves the gun. */
    public static void spawned(EntityKineticBullet bullet) {
        if (bullet.getOwner() instanceof LivingEntity shooter) {
            Vec3 velocity = bullet.getDeltaMovement();
            muzzleFlash(shooter.getId(), bullet.getX(), bullet.getY(), bullet.getZ(), velocity.x, velocity.y, velocity.z, MuzzleRule.opacity(shooter.getMainHandItem()));
        }
    }

    /** One brief light per shooter per tick, a little ahead of the eye along the shot; dimmed or hidden by the muzzle. */
    private static void muzzleFlash(int shooterId, double x, double y, double z, double dx, double dy, double dz, float visibility) {
        if (!TracerSettings.lights() || visibility <= 0 || (shooterId == lastMuzzleShooter && ticks == lastMuzzleTick)) {
            return;
        }
        lastMuzzleShooter = shooterId;
        lastMuzzleTick = ticks;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double scale = length < 1.0E-6 ? 0 : MUZZLE_AHEAD / length;
        double fx = x + dx * scale, fy = y + dy * scale, fz = z + dz * scale;
        int level = Math.max(1, Math.round(MUZZLE_LIGHT * visibility));
        MuzzleLights.Light light = MuzzleLights.start(fx, fy, fz, level);
        if (light != null) {
            FLASHES.add(new Flash(light, ticks + FLASH_TICKS));
        }
        if (Diagnostics.on(Diagnostics.LIGHTS)) {
            Diagnostics.log("muzzle flash for {} at ({}, {}, {}) level {}: {}", shooterId, fx, fy, fz, level, light != null ? "lit" : "refused (cap or no LambDynamicLights)");
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        ticks++;
        for (int i = FLASHES.size() - 1; i >= 0; i--) {
            Flash flash = FLASHES.get(i);
            if (ticks >= flash.expires) {
                flash.light.stop();
                FLASHES.remove(i);
            }
        }
        for (int i = ACTIVE.size() - 1; i >= 0; i--) {
            if (!ACTIVE.get(i).advance()) {
                ACTIVE.remove(i);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || ACTIVE.isEmpty()) {
            return;
        }
        TextureAtlasSprite sprite = Streaks.sprite();
        if (sprite == null) {
            return;
        }
        Vec3 eye = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Streaks.draw(event, out -> {
            for (Tracer tracer : ACTIVE) {
                tracer.draw(out, sprite, eye, partial);
            }
        });
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE.clear();
        FLASHES.clear();
        MuzzleLights.clear();
    }

    private record Flash(MuzzleLights.Light light, int expires) {
    }

    private static final class Tracer {
        /** Fraction of one tick's travel the streak spans, as TaCZ's own tracer does. */
        private static final float TRAIL = 0.85F;
        /** Distance over which a first-person tracer moves from the muzzle onto the true path. */
        private static final float MUZZLE_BLEND = 50;
        /** How far the colour cools by the end of the path. */
        private static final float COOLING = 0.45F;
        /** TaCZ's own tracer width, varied by a fifth either way like Spark Debris. */
        private static final float BASE_WIDTH = 0.005F;
        /** Like TaCZ's tracer, wider with distance beyond this so it stays the same thin line on screen. */
        private static final float WIDTH_DISTANCE = 3.5F;

        private final double startX, startY, startZ;
        /** Point offsets from the start, the start itself first, and the distance along the path to each. */
        private final float[] points;
        private final float[] along;
        private final float total, speed, trail, opacity, widthA, widthB;
        private final int color;
        private final Vector3f muzzle;
        private int age;

        Tracer(TracerPayload p, Minecraft mc) {
            startX = p.x();
            startY = p.y();
            startZ = p.z();
            int count = p.path().length / 3 + 1;
            points = new float[count * 3];
            System.arraycopy(p.path(), 0, points, 3, p.path().length);
            along = new float[count];
            for (int i = 1; i < count; i++) {
                float dx = points[i * 3] - points[i * 3 - 3], dy = points[i * 3 + 1] - points[i * 3 - 2], dz = points[i * 3 + 2] - points[i * 3 - 1];
                along[i] = along[i - 1] + (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            }
            total = along[count - 1];
            speed = Math.max(1, p.speed());
            trail = TRAIL * speed * TracerSettings.length();
            opacity = p.opacity() * TracerSettings.opacity();
            // Like Spark Debris: each tracer a little thicker or thinner, its two crossed strips of their own widths.
            float width = BASE_WIDTH * (p.size() > 0 ? p.size() : 1) * (1 + (RANDOM.nextFloat() * 2 - 1) * 0.2F);
            widthA = width * (0.4F + RANDOM.nextFloat() * 0.7F);
            widthB = width * (0.4F + RANDOM.nextFloat() * 0.7F);
            int personal = TracerSettings.color();
            color = personal >= 0 ? personal : p.customColor() ? p.color() : ammoColor(p);
            boolean firstPerson = mc.options.getCameraType().isFirstPerson() && mc.player != null && mc.player.getId() == p.shooterId();
            muzzle = firstPerson ? FirstPersonRenderMath.worldOffset(mc.gameRenderer.getMainCamera().rotation(), GunItemRendererWrapper.muzzleRenderOffset) : null;
        }

        private static int ammoColor(TracerPayload p) {
            float[] rgb = TimelessAPI.getClientAmmoIndex(p.ammoId()).map(ClientAmmoIndex::getTracerColor).orElse(null);
            if (rgb == null || rgb.length < 3) {
                return FALLBACK_COLOR;
            }
            return Math.round(Math.clamp(rgb[0], 0, 1) * 255) << 16 | Math.round(Math.clamp(rgb[1], 0, 1) * 255) << 8 | Math.round(Math.clamp(rgb[2], 0, 1) * 255);
        }

        /** False once the whole streak has passed the end of the path. */
        boolean advance() {
            age++;
            return speed * age - trail < total;
        }

        void draw(VertexConsumer out, TextureAtlasSprite sprite, Vec3 eye, float partial) {
            float travelled = speed * (age + partial);
            float head = Math.min(total, travelled), tail = Math.max(0, Math.min(total, travelled - trail));
            if (head - tail < 1.0E-3F) {
                return;
            }
            int hi = segment(head), ti = segment(tail);
            float hf = fraction(hi, head), tf = fraction(ti, tail);
            double hx = startX + lerp(hi, 0, hf), hy = startY + lerp(hi, 1, hf), hz = startZ + lerp(hi, 2, hf);
            double tx = startX + lerp(ti, 0, tf), ty = startY + lerp(ti, 1, tf), tz = startZ + lerp(ti, 2, tf);
            if (muzzle != null) {
                float hb = Math.max(0, MUZZLE_BLEND - head) / MUZZLE_BLEND, tb = Math.max(0, MUZZLE_BLEND - tail) / MUZZLE_BLEND;
                hx += muzzle.x * hb;
                hy += muzzle.y * hb;
                hz += muzzle.z * hb;
                tx += muzzle.x * tb;
                ty += muzzle.y * tb;
                tz += muzzle.z * tb;
            }
            double dx = hx - eye.x, dy = hy - eye.y, dz = hz - eye.z;
            double distanceSquared = dx * dx + dy * dy + dz * dz;
            if (distanceSquared > DRAW_RANGE_SQUARED) {
                return;
            }
            float scale = (float) Math.max(1, Math.sqrt(distanceSquared) / WIDTH_DISTANCE);
            // Fades out as the tail closes on the end of the path.
            float fade = Math.clamp((total - tail) / Math.max(trail, 1.0E-3F), 0, 1);
            float cool = 1 - COOLING * (total > 0 ? head / total : 1);
            int r = Math.round((color >> 16 & 255) * cool), g = Math.round((color >> 8 & 255) * cool), b = Math.round((color & 255) * cool);
            Streaks.crossed(out, sprite, (float) dx, (float) dy, (float) dz, (float) (tx - eye.x), (float) (ty - eye.y), (float) (tz - eye.z),
                    widthA * scale, widthB * scale, r << 16 | g << 8 | b, opacity * fade);
        }

        /** Index of the segment holding distance {@code d}: between point i and i + 1. */
        private int segment(float d) {
            int last = along.length - 2;
            for (int i = 0; i < last; i++) {
                if (d < along[i + 1]) {
                    return i;
                }
            }
            return Math.max(0, last);
        }

        private float fraction(int i, float d) {
            float length = along[i + 1] - along[i];
            return length < 1.0E-6F ? 1 : Math.clamp((d - along[i]) / length, 0, 1);
        }

        private double lerp(int i, int axis, float f) {
            float a = points[i * 3 + axis], b = points[i * 3 + 3 + axis];
            return a + (b - a) * f;
        }
    }
}
