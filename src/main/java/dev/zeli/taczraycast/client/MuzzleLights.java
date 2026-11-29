package dev.zeli.taczraycast.client;

import java.util.ArrayList;

/**
 * Brief point lights through LambDynamicLights. This class never touches LambDynamicLights types, so it works whether
 * or not that mod is installed; {@link RaycastDynamicLights} installs the backend when it is. Client thread only.
 */
final class MuzzleLights {
    /** Lights at once; further flashes are refused until one goes out. */
    private static final int MAX_ACTIVE = 8;
    private static final ArrayList<Light> LIT = new ArrayList<>(MAX_ACTIVE);
    private static volatile Backend backend;

    interface Light {
        void stop();
    }

    interface Backend {
        Light start(double x, double y, double z, int level, Runnable onStop);
    }

    private MuzzleLights() {
    }

    static void install(Backend installed) {
        backend = installed;
    }

    /** A new light, or null when LambDynamicLights is absent or too many are lit. */
    static Light start(double x, double y, double z, int level) {
        Backend current = backend;
        if (current == null || level <= 0 || LIT.size() >= MAX_ACTIVE) {
            return null;
        }
        Light[] made = new Light[1];
        made[0] = current.start(x, y, z, level, () -> LIT.remove(made[0]));
        LIT.add(made[0]);
        return made[0];
    }

    /** Puts out every light, for logout and world changes. */
    static void clear() {
        for (int i = LIT.size() - 1; i >= 0; i--) {
            LIT.get(i).stop();
        }
    }
}
