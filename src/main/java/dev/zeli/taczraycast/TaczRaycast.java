package dev.zeli.taczraycast;

import dev.zeli.taczraycast.client.Tracers;
import dev.zeli.taczraycast.config.ClientConfig;
import dev.zeli.taczraycast.config.ServerConfig;
import dev.zeli.taczraycast.network.TracerPayload;
import dev.zeli.taczraycast.server.LagCompensation;
import dev.zeli.taczraycast.server.LegacyConfig;
import dev.zeli.taczraycast.server.TracerRule;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(TaczRaycast.MOD_ID)
public final class TaczRaycast {
    public static final String MOD_ID = "tacz_raycast";
    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, MOD_ID);
    /** Exists for its sprite, which tracers are drawn with; nothing spawns it as a particle. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> STREAK = PARTICLES.register("streak", () -> new SimpleParticleType(false));

    public TaczRaycast(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        PARTICLES.register(modBus);
        modBus.addListener(TaczRaycast::registerPayloads);
        modBus.addListener((ModConfigEvent.Loading event) -> configChanged(event));
        modBus.addListener((ModConfigEvent.Reloading event) -> configChanged(event));
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> LegacyConfig.convert(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            TracerRule.forget();
            LagCompensation.forget();
        });
    }

    private static void configChanged(ModConfigEvent event) {
        if (event.getConfig().getSpec() == ServerConfig.SPEC) {
            ServerConfig.apply();
        } else if (event.getConfig().getSpec() == ClientConfig.SPEC) {
            ClientConfig.apply();
        } else {
            return;
        }
        if (Diagnostics.on(Diagnostics.SETTINGS)) {
            Diagnostics.log("{} settings {}", event.getConfig().getType().extension(), event instanceof ModConfigEvent.Reloading ? "changed" : "loaded");
        }
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("2").playToClient(TracerPayload.TYPE, TracerPayload.CODEC, (payload, context) -> Tracers.receive(payload));
    }
}
