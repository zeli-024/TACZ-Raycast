package dev.zeli.taczraycast;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

/**
 * Optional logging to latest.log, chosen per channel in the client settings. Nothing is written unless the master
 * switch and the channel are both on. Callers check {@link #on} first so a disabled channel costs one comparison.
 * Server channels log where the server runs on this machine (singleplayer or a LAN host).
 */
public final class Diagnostics {
    public static final int SHOTS = 1, HITS = 2, LAG = 4, TRACERS = 8, LIGHTS = 16, SETTINGS = 32;
    public static final int MASTER = 64;
    private static final int ALL = 127;
    private static final Logger LOGGER = LogUtils.getLogger();
    private static volatile int flags;

    private Diagnostics() {
    }

    public static boolean on(int channel) {
        int current = flags;
        return (current & MASTER) != 0 && (current & channel) != 0;
    }

    public static void log(String message, Object... args) {
        LOGGER.info("[TaCZ Raycast] " + message, args);
    }

    public static void apply(int newFlags) {
        flags = newFlags & ALL;
    }
}
