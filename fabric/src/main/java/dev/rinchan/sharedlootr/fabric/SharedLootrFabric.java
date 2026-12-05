package dev.rinchan.sharedlootr.fabric;

import dev.rinchan.sharedlootr.SharedLootr;
import dev.rinchan.sharedlootr.config.SharedLootrConfig;
import dev.rinchan.sharedlootr.pool.PlayerPoolResolver;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class SharedLootrFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        SharedLootr.init(FabricLoader.getInstance().getConfigDir());
        FabricConfigSync.registerServer();
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            PlayerPoolResolver.setServerPlayerLookup(uuid -> server.getPlayerList().getPlayer(uuid));
            SharedLootrConfig.setLocalSaveListener(updated -> broadcastConfig(server, updated));
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            SharedLootrConfig.setLocalSaveListener(null);
            PlayerPoolResolver.setServerPlayerLookup(null);
            PlayerPoolResolver.clearCache();
        });
    }

    private static void broadcastConfig(MinecraftServer server, SharedLootrConfig config) {
        if (!server.isDedicatedServer() && SharedLootrConfig.hasRemoteOverride()) {
            SharedLootrConfig.applyRemoteOverride(config.sharingMode(), config.soloPlayersSharePool());
        }
        server.execute(() -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                FabricConfigSync.sendToPlayer(player, config);
            }
        });
    }
}
