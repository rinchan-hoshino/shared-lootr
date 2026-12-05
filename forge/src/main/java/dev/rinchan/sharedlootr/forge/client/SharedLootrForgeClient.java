package dev.rinchan.sharedlootr.forge.client;

import dev.rinchan.sharedlootr.client.ClientChunkRefresher;
import dev.rinchan.sharedlootr.client.SharedLootrConfigScreen;
import dev.rinchan.sharedlootr.config.SharedLootrConfig;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;

public final class SharedLootrForgeClient {
    private SharedLootrForgeClient() {
    }

    public static void registerClient() {
        ModLoadingContext.get().registerExtensionPoint(
                ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new SharedLootrConfigScreen(parent)));
        SharedLootrConfig.setRemoteChangeListener(ClientChunkRefresher::refresh);
        MinecraftForge.EVENT_BUS.addListener(SharedLootrForgeClient::onClientLoggingOut);
    }

    private static void onClientLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        SharedLootrConfig.clearRemoteOverride();
    }
}
