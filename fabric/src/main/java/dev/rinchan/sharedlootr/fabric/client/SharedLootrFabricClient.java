package dev.rinchan.sharedlootr.fabric.client;

import dev.rinchan.sharedlootr.client.ClientChunkRefresher;
import dev.rinchan.sharedlootr.config.SharedLootrConfig;
import net.fabricmc.api.ClientModInitializer;

public final class SharedLootrFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SharedLootrConfig.setRemoteChangeListener(ClientChunkRefresher::refresh);
        FabricConfigSyncClient.registerClient();
    }
}
