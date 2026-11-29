package dev.zeli.taczraycast;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.TranslatableEnum;

/** How fired bullets resolve. Spread is applied by TaCZ before any of these, so it is kept in every mode. */
public enum HitscanMode implements TranslatableEnum {
    /** The whole flight resolves on the firing tick along a straight line. */
    DIRECT,
    /** The whole flight resolves on the firing tick along the bullet's own arc. */
    BALLISTIC,
    /** TaCZ's own flying bullets. */
    OFF;

    @Override
    public Component getTranslatedName() {
        return Component.translatable(TaczRaycast.MOD_ID + ".configuration.hitscan.mode." + name().toLowerCase(Locale.ROOT));
    }
}
