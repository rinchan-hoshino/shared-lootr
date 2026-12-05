package dev.rinchan.sharedlootr.fabric;

import dev.rinchan.sharedlootr.config.SharedLootrConfig;
import dev.rinchan.sharedlootr.network.ConfigSyncPayload;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.Method;

/**
 * S2C effective config synchronization for Fabric 1.21.1 and 26.x.
 */
public final class FabricConfigSync {
    private FabricConfigSync() {
    }

    public static void registerServer() {
        playS2CRegistry().register(ConfigSyncPayload.TYPE, ConfigSyncPayload.STREAM_CODEC);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                sendToPlayer(handler.player, SharedLootrConfig.local()));
    }

    @SuppressWarnings("unchecked")
    private static PayloadTypeRegistry<RegistryFriendlyByteBuf> playS2CRegistry() {
        for (String methodName : new String[]{"clientboundPlay", "playS2C"}) {
            try {
                Method method = PayloadTypeRegistry.class.getMethod(methodName);
                return (PayloadTypeRegistry<RegistryFriendlyByteBuf>) method.invoke(null);
            } catch (NoSuchMethodException ignored) {
                // Fabric API 1.21.x uses playS2C(), while 26.x renamed it to clientboundPlay().
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Failed to resolve Fabric PayloadTypeRegistry." + methodName + "()", e);
            }
        }
        throw new IllegalStateException("Unsupported Fabric PayloadTypeRegistry API: neither clientboundPlay() nor playS2C() found");
    }

    public static void sendToPlayer(ServerPlayer player, SharedLootrConfig config) {
        if (ServerPlayNetworking.canSend(player, ConfigSyncPayload.TYPE)) {
            ServerPlayNetworking.send(player, ConfigSyncPayload.fromConfig(config));
        }
    }
}
