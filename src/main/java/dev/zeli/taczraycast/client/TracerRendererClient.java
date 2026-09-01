package dev.zeli.taczraycast.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public final class TracerRendererClient {
    private TracerRendererClient() {
    }

    public static void doRender(Vec3 start, Vec3 direction, double distance) {
        ParticleOptions particle = (ParticleOptions) BuiltInRegistries.PARTICLE_TYPE.get(
                ResourceLocation.fromNamespaceAndPath("minecraft", "end_rod")
        );
        if (particle == null) {
            return;
        }

        ParticleEngine particleEngine = Minecraft.getInstance().particleEngine;
        for (double traveled = 1.0; traveled <= distance; traveled += 0.5) {
            double x = start.x + direction.x * traveled;
            double y = start.y + direction.y * traveled;
            double z = start.z + direction.z * traveled;
            Particle spawned = particleEngine.createParticle(particle, x, y, z, 0.0, 0.0, 0.0);
            if (spawned != null) {
                spawned.setLifetime(3);
            }
        }

        Particle finalParticle = particleEngine.createParticle(
                particle,
                start.x + direction.x * distance,
                start.y + direction.y * distance,
                start.z + direction.z * distance,
                0.0,
                0.0,
                0.0
        );
        if (finalParticle != null) {
            finalParticle.setLifetime(2);
        }
    }
}
