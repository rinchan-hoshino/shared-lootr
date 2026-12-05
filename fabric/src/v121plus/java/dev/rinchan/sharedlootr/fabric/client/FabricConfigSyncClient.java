package dev.rinchan.sharedlootr.fabric.client;

import dev.rinchan.sharedlootr.config.SharedLootrConfig;
import dev.rinchan.sharedlootr.network.ConfigSyncPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/**
 * Client-side S2C config sync receiver and disconnect cleanup for Fabric 1.21.1 and 26.x.
 */
public final class FabricConfigSyncClient {
    private FabricConfigSyncClient() {
    }

    public static void registerClient() {
        ClientPlayNetworking.registerGlobalReceiver(
                ConfigSyncPayload.TYPE,
                (payload, context) -> context.client().execute(() ->
                        SharedLootrConfig.applyRemoteOverride(payload.sharingMode(), payload.soloPlayersSharePool())));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                SharedLootrConfig.clearRemoteOverride());
    }
}
