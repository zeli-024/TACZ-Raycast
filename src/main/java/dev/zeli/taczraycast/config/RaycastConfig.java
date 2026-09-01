package dev.zeli.taczraycast.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class RaycastConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.IntValue MAX_RAYCAST_DISTANCE;
    public static final ModConfigSpec.BooleanValue SKIP_EXPLOSIVE;
    public static final ModConfigSpec.BooleanValue ENABLE_TRACERS;
    public static final ModConfigSpec.DoubleValue TRACER_CHANCE;
    public static final ModConfigSpec.DoubleValue DAMAGE_MULTIPLIER;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("TaCZ Raycast Configuration").push("general");

        ENABLED = builder
                .comment("Enable instant raycast bullets. Set to false to use normal TaCZ projectile bullets.")
                .define("enabled", true);
        MAX_RAYCAST_DISTANCE = builder
                .comment("Maximum raycast distance in blocks. 0 = use bullet's natural max range (lifeSecond * speed).")
                .defineInRange("maxRaycastDistance", 0, 0, 1024);
        SKIP_EXPLOSIVE = builder
                .comment("If true, explosive projectiles (rockets, grenades) keep normal projectile behavior.")
                .define("skipExplosive", true);
        ENABLE_TRACERS = builder
                .comment("Enable glowing tracer lines for raycast bullets.")
                .define("enableTracers", true);
        TRACER_CHANCE = builder
                .comment("Chance (0.0 to 1.0) that a tracer will spawn when shooting. 1.0 = every shot, 0.5 = 50% chance.")
                .defineInRange("tracerChance", 1.0, 0.0, 1.0);
        DAMAGE_MULTIPLIER = builder
                .comment("Damage multiplier for raycast bullets. Default 1.0 preserves the gun pack's configured damage.")
                .defineInRange("damageMultiplier", 1.0, 0.0, 100.0);

        builder.pop();
        SPEC = builder.build();
    }

    private RaycastConfig() {
    }
}
