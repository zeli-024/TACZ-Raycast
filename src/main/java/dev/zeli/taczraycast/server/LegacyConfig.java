package dev.zeli.taczraycast.server;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import dev.zeli.taczraycast.HitscanMode;
import dev.zeli.taczraycast.config.ServerConfig;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

/** Carries a world's 1.0.0 settings over once, then removes the old file. */
public final class LegacyConfig {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String OLD_FILE = "tacz-raycast-server.toml";

    private LegacyConfig() {
    }

    public static void convert(MinecraftServer server) {
        Path old = server.getWorldPath(LevelResource.ROOT).resolve("serverconfig").resolve(OLD_FILE);
        if (!Files.isRegularFile(old)) {
            return;
        }
        try (CommentedFileConfig config = CommentedFileConfig.of(old)) {
            config.load();
            if (!config.<Boolean>getOrElse("general.enabled", true)) {
                ServerConfig.MODE.set(HitscanMode.OFF);
            }
            ServerConfig.MAX_RANGE.set(Math.clamp(config.<Number>getOrElse("general.maxRaycastDistance", 0).intValue(), 0, 2048));
            ServerConfig.AFFECT_EXPLOSIVES.set(!config.<Boolean>getOrElse("general.skipExplosive", true));
            double damage = config.<Number>getOrElse("general.damageMultiplier", 1.0).doubleValue();
            ServerConfig.DAMAGE_PERCENT.set((int) Math.clamp(Math.round(damage * 100), 1, 1000));
        } catch (RuntimeException e) {
            LOGGER.warn("Could not read {}; its settings were not carried over.", old, e);
            return;
        }
        ServerConfig.SPEC.save();
        ServerConfig.apply();
        try {
            Files.delete(old);
        } catch (IOException e) {
            LOGGER.warn("Could not remove {} after carrying its settings over.", old, e);
        }
    }
}
