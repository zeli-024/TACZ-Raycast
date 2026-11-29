package dev.zeli.taczraycast.config;

import dev.zeli.taczraycast.HitscanMode;
import dev.zeli.taczraycast.TaczRaycast;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Per-world server settings; every change is pushed into {@link RaycastSettings} at once. */
public final class ServerConfig {
    private static final String LABEL = TaczRaycast.MOD_ID + ".configuration.";
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.EnumValue<HitscanMode> MODE;
    public static final ModConfigSpec.BooleanValue AFFECT_EXPLOSIVES;
    public static final ModConfigSpec.IntValue MAX_RANGE;
    public static final ModConfigSpec.IntValue DAMAGE_PERCENT;
    public static final ModConfigSpec.BooleanValue LAG_COMPENSATION;
    public static final ModConfigSpec.IntValue LAG_CAP_MS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("hitscan");
        MODE = builder.comment("How bullets travel. Direct goes straight, Ballistic follows the bullet's drop, Off leaves TaCZ's own bullets. Spread is kept in every mode.")
                .translation(LABEL + "hitscan.mode").defineEnum("mode", HitscanMode.DIRECT);
        AFFECT_EXPLOSIVES = builder.comment("Explosive rounds hit instantly too, instead of flying normally.")
                .translation(LABEL + "hitscan.affectExplosives").define("affectExplosives", false);
        MAX_RANGE = builder.comment("Furthest a hitscan bullet travels, in blocks. 0 uses the bullet's own lifetime.")
                .translation(LABEL + "hitscan.maxRange").defineInRange("maxRange", 0, 0, 2048);
        DAMAGE_PERCENT = builder.comment("Damage of hitscan bullets, in percent of the gun pack's damage.")
                .translation(LABEL + "hitscan.damagePercent").defineInRange("damagePercent", 100, 1, 1000);
        builder.pop().push("lagCompensation");
        LAG_COMPENSATION = builder.comment("Shots hit players and mobs where the shooter saw them, despite ping. Replaces TaCZ's own latency fix while on.")
                .translation(LABEL + "lagCompensation.enabled").define("enabled", true);
        LAG_CAP_MS = builder.comment("Furthest back a shot is checked, in milliseconds. Longer helps high-ping players but lets shots land just after cover.")
                .translation(LABEL + "lagCompensation.maxRewindMs").defineInRange("maxRewindMs", 250, 50, 500);
        builder.pop();
        SPEC = builder.build();
    }

    private ServerConfig() {
    }

    /** Pushes the file's values into the live settings. */
    public static void apply() {
        RaycastSettings.apply(MODE.get(), AFFECT_EXPLOSIVES.get(), MAX_RANGE.get(), DAMAGE_PERCENT.get(), LAG_COMPENSATION.get(), LAG_CAP_MS.get());
    }
}
