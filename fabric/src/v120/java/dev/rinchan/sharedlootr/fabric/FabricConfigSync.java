package dev.rinchan.sharedlootr.fabric;

import dev.rinchan.sharedlootr.SharedLootr;
import dev.rinchan.sharedlootr.config.SharedLootrConfig;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * S2C effective config synchronization for Fabric 1.20.1.
 */
public final class FabricConfigSync {
    public static final ResourceLocation CHANNEL_ID = new ResourceLocation(SharedLootr.MOD_ID, "config_sync");

    private FabricConfigSync() {
    }

    public static void registerServer() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                sendToPlayer(handler.player, SharedLootrConfig.local()));
    }

    public static void sendToPlayer(ServerPlayer player, SharedLootrConfig config) {
        if (ServerPlayNetworking.canSend(player, CHANNEL_ID)) {
            FriendlyByteBuf buf = PacketByteBufs.create();
            buf.writeByte(config.sharingMode().ordinal());
            buf.writeBoolean(config.soloPlayersSharePool());
            ServerPlayNetworking.send(player, CHANNEL_ID, buf);
        }
    }
}
