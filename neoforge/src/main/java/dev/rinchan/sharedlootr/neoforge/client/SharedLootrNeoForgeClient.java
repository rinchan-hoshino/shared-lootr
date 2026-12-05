package dev.rinchan.sharedlootr.neoforge.client;

import dev.rinchan.sharedlootr.SharedLootr;
import dev.rinchan.sharedlootr.client.ClientChunkRefresher;
import dev.rinchan.sharedlootr.client.SharedLootrConfigScreen;
import dev.rinchan.sharedlootr.config.SharedLootrConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = SharedLootr.MOD_ID, dist = Dist.CLIENT)
public final class SharedLootrNeoForgeClient {
    public SharedLootrNeoForgeClient(ModContainer container) {
        container.registerExtensionPoint(
                IConfigScreenFactory.class,
                (modContainer, parent) -> new SharedLootrConfigScreen(parent));
        SharedLootrConfig.setRemoteChangeListener(ClientChunkRefresher::refresh);
        NeoForge.EVENT_BUS.addListener(
                ClientPlayerNetworkEvent.LoggingOut.class,
                event -> SharedLootrConfig.clearRemoteOverride());
    }
}
