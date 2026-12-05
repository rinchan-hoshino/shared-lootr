package dev.rinchan.sharedlootr.neoforge;

import dev.rinchan.sharedlootr.SharedLootr;
import dev.rinchan.sharedlootr.config.SharedLootrConfig;
import dev.rinchan.sharedlootr.network.ConfigSyncPayload;
import dev.rinchan.sharedlootr.pool.PlayerPoolResolver;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(SharedLootr.MOD_ID)
public final class SharedLootrNeoForge {
    public SharedLootrNeoForge(IEventBus modBus) {
        SharedLootr.init(FMLPaths.CONFIGDIR.get());
        modBus.addListener(RegisterPayloadHandlersEvent.class, SharedLootrNeoForge::onRegisterPayloads);
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class, SharedLootrNeoForge::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, SharedLootrNeoForge::onServerStarted);
        NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class, SharedLootrNeoForge::onServerStopped);
    }

    private static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(
                ConfigSyncPayload.TYPE,
                ConfigSyncPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        SharedLootrConfig.applyRemoteOverride(payload.sharingMode(), payload.soloPlayersSharePool()))
        );
    }

    private static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sendToPlayer(player, SharedLootrConfig.local());
        }
    }

    private static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        PlayerPoolResolver.setServerPlayerLookup(uuid -> server.getPlayerList().getPlayer(uuid));
        SharedLootrConfig.setLocalSaveListener(updated -> broadcastConfig(server, updated));
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        SharedLootrConfig.setLocalSaveListener(null);
        PlayerPoolResolver.setServerPlayerLookup(null);
        PlayerPoolResolver.clearCache();
    }

    private static void broadcastConfig(MinecraftServer server, SharedLootrConfig config) {
        if (!server.isDedicatedServer() && SharedLootrConfig.hasRemoteOverride()) {
            SharedLootrConfig.applyRemoteOverride(config.sharingMode(), config.soloPlayersSharePool());
        }
        server.execute(() -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                sendToPlayer(player, config);
            }
        });
    }

    private static void sendToPlayer(ServerPlayer player, SharedLootrConfig config) {
        if (player.connection != null && player.connection.hasChannel(ConfigSyncPayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, ConfigSyncPayload.fromConfig(config));
        }
    }
}
