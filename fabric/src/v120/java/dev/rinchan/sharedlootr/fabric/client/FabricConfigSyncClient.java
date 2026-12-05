package dev.rinchan.sharedlootr.fabric.client;

import dev.rinchan.sharedlootr.config.SharedLootrConfig;
import dev.rinchan.sharedlootr.config.SharingMode;
import dev.rinchan.sharedlootr.fabric.FabricConfigSync;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/**
 * Client-side S2C config sync receiver and disconnect cleanup for Fabric 1.20.1.
 */
public final class FabricConfigSyncClient {
    private FabricConfigSyncClient() {
    }

    public static void registerClient() {
        ClientPlayNetworking.registerGlobalReceiver(
                FabricConfigSync.CHANNEL_ID,
                (client, handler, buf, responseSender) -> {
                    byte modeOrdinal = buf.readByte();
                    boolean soloPlayersSharePool = buf.readBoolean();
                    client.execute(() -> SharedLootrConfig.applyRemoteOverride(
                            SharingMode.fromOrdinal(modeOrdinal),
                            soloPlayersSharePool));
                });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                SharedLootrConfig.clearRemoteOverride());
    }
}
