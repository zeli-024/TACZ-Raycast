package dev.zeli.taczraycast.client;

import dev.zeli.taczraycast.TaczRaycast;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = TaczRaycast.MOD_ID, dist = Dist.CLIENT)
public final class TaczRaycastClient {
    public TaczRaycastClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener(Streaks::register);
    }
}
