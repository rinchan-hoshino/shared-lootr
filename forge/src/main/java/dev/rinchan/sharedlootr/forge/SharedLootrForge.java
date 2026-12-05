package dev.rinchan.sharedlootr.forge;

import dev.rinchan.sharedlootr.SharedLootr;
import dev.rinchan.sharedlootr.config.SharedLootrConfig;
import dev.rinchan.sharedlootr.forge.client.SharedLootrForgeClient;
import dev.rinchan.sharedlootr.pool.PlayerPoolResolver;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.server.ServerLifecycleHooks;

@Mod(SharedLootr.MOD_ID)
public final class SharedLootrForge {
    public SharedLootrForge() {
        SharedLootr.init(FMLPaths.CONFIGDIR.get());
        ForgeConfigSync.register();
        PlayerPoolResolver.setServerPlayerLookup(uuid -> {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            return server != null ? server.getPlayerList().getPlayer(uuid) : null;
        });
        MinecraftForge.EVENT_BUS.addListener(SharedLootrForge::onPlayerLoggedIn);
        MinecraftForge.EVENT_BUS.addListener(SharedLootrForge::onServerStarted);
        MinecraftForge.EVENT_BUS.addListener(SharedLootrForge::onServerStopped);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> SharedLootrForgeClient::registerClient);
    }

    private static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ForgeConfigSync.sendToPlayer(player, SharedLootrConfig.local());
        }
    }

    private static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        SharedLootrConfig.setLocalSaveListener(updated -> broadcastConfig(server, updated));
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        SharedLootrConfig.setLocalSaveListener(null);
        PlayerPoolResolver.clearCache();
    }

    private static void broadcastConfig(MinecraftServer server, SharedLootrConfig config) {
        if (!server.isDedicatedServer() && SharedLootrConfig.hasRemoteOverride()) {
            SharedLootrConfig.applyRemoteOverride(config.sharingMode(), config.soloPlayersSharePool());
        }
        server.execute(() -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                ForgeConfigSync.sendToPlayer(player, config);
            }
        });
    }
}
