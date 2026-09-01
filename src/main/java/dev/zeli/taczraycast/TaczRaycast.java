package dev.zeli.taczraycast;

import dev.zeli.taczraycast.config.RaycastConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(TaczRaycast.MOD_ID)
public final class TaczRaycast {
    public static final String MOD_ID = "tacz_raycast";
    public static final Logger LOGGER = LogManager.getLogger("TaCZ-Raycast");

    public TaczRaycast(ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.SERVER, RaycastConfig.SPEC, "tacz-raycast-server.toml");
        LOGGER.info("TaCZ Raycast loaded.");
    }
}
