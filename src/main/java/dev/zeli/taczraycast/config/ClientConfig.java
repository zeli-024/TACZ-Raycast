package dev.zeli.taczraycast.config;

import dev.zeli.taczraycast.Diagnostics;
import dev.zeli.taczraycast.TaczRaycast;
import java.util.regex.Pattern;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Personal settings; every change is pushed into {@link TracerSettings} and {@link Diagnostics} at once. */
public final class ClientConfig {
    private static final String LABEL = TaczRaycast.MOD_ID + ".configuration.";
    private static final Pattern HEX_COLOR = Pattern.compile("#?[0-9A-Fa-f]{6}");
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue TRACERS;
    public static final ModConfigSpec.IntValue OPACITY;
    public static final ModConfigSpec.IntValue LENGTH;
    public static final ModConfigSpec.BooleanValue CUSTOM_COLOR;
    public static final ModConfigSpec.ConfigValue<String> COLOR;
    public static final ModConfigSpec.BooleanValue LIGHTS;
    public static final ModConfigSpec.BooleanValue LOGGING;
    public static final ModConfigSpec.BooleanValue LOG_SHOTS;
    public static final ModConfigSpec.BooleanValue LOG_HITS;
    public static final ModConfigSpec.BooleanValue LOG_LAG;
    public static final ModConfigSpec.BooleanValue LOG_SETTINGS;
    public static final ModConfigSpec.BooleanValue LOG_TRACERS;
    public static final ModConfigSpec.BooleanValue LOG_LIGHTS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("tracers");
        TRACERS = builder.comment("Draws a glowing streak along each hitscan shot.")
                .translation(LABEL + "tracers.enabled").define("enabled", true);
        OPACITY = builder.comment("How solid tracers look, in percent.")
                .translation(LABEL + "tracers.opacity").defineInRange("opacityPercent", 100, 10, 100);
        LENGTH = builder.comment("How long each streak is compared to the bullet's speed, in percent.")
                .translation(LABEL + "tracers.length").defineInRange("lengthPercent", 100, 25, 200);
        CUSTOM_COLOR = builder.comment("Uses your own color instead of each ammo's tracer color.")
                .translation(LABEL + "tracers.customColor").define("customColor", false);
        COLOR = builder.comment("Your tracer color as a hex code, such as #FFD58A.")
                .translation(LABEL + "tracers.color").define("color", "#FFD58A", value -> value instanceof String text && HEX_COLOR.matcher(text).matches());
        builder.pop().push("lights");
        LIGHTS = builder.comment("A brief LambDynamicLights flash where each shot leaves the gun.")
                .translation(LABEL + "lights.enabled").define("enabled", true);
        builder.pop().push("diagnostics");
        LOGGING = builder.comment("Writes the channels turned on below to latest.log.")
                .translation(LABEL + "diagnostics.enabled").define("enabled", false);
        LOG_SHOTS = builder.comment("Each hitscan flight: where it started, how far it went and why it stopped.")
                .translation(LABEL + "diagnostics.shots").define("shots", false);
        LOG_HITS = builder.comment("Every entity and block a bullet hits.")
                .translation(LABEL + "diagnostics.hits").define("hits", false);
        LOG_LAG = builder.comment("How far back each target was checked, and where it was.")
                .translation(LABEL + "diagnostics.lagCompensation").define("lagCompensation", false);
        LOG_SETTINGS = builder.comment("Settings as they are loaded or changed.")
                .translation(LABEL + "diagnostics.settings").define("settings", false);
        LOG_TRACERS = builder.comment("Tracers received, and any dropped at the limit.")
                .translation(LABEL + "diagnostics.tracers").define("tracers", false);
        LOG_LIGHTS = builder.comment("Flashes lit or refused at the light limit.")
                .translation(LABEL + "diagnostics.lights").define("lights", false);
        builder.pop();
        SPEC = builder.build();
    }

    private ClientConfig() {
    }

    /** Pushes the file's values into the live settings. */
    public static void apply() {
        TracerSettings.apply(TRACERS.get(), OPACITY.get(), LENGTH.get(), CUSTOM_COLOR.get(), Integer.parseInt(COLOR.get().replace("#", ""), 16), LIGHTS.get());
        Diagnostics.apply((LOGGING.get() ? Diagnostics.MASTER : 0) | (LOG_SHOTS.get() ? Diagnostics.SHOTS : 0) | (LOG_HITS.get() ? Diagnostics.HITS : 0)
                | (LOG_LAG.get() ? Diagnostics.LAG : 0) | (LOG_SETTINGS.get() ? Diagnostics.SETTINGS : 0) | (LOG_TRACERS.get() ? Diagnostics.TRACERS : 0)
                | (LOG_LIGHTS.get() ? Diagnostics.LIGHTS : 0));
    }
}
