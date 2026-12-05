package dev.rinchan.sharedlootr.forge;

import dev.rinchan.sharedlootr.SharedLootr;
import dev.rinchan.sharedlootr.config.SharedLootrConfig;
import dev.rinchan.sharedlootr.config.SharingMode;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Optional 2-byte S2C config synchronization channel for Forge 1.20.1.
 * Accepts missing/vanilla peers so unmodded clients or servers never fail handshake.
 */
public final class ForgeConfigSync {
    private static final String PROTOCOL_VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(SharedLootr.MOD_ID, "config_sync"),
            () -> PROTOCOL_VERSION,
            ForgeConfigSync::isCompatibleVersion,
            ForgeConfigSync::isCompatibleVersion
    );

    private static boolean registered;

    private ForgeConfigSync() {
    }

    private static boolean isCompatibleVersion(String version) {
        return PROTOCOL_VERSION.equals(version)
                || NetworkRegistry.ABSENT.equals(version)
                || NetworkRegistry.ACCEPTVANILLA.equals(version);
    }

    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;
        CHANNEL.registerMessage(
                0,
                ConfigSyncMessage.class,
                ConfigSyncMessage::encode,
                ConfigSyncMessage::decode,
                ConfigSyncMessage::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
    }

    public static void sendToPlayer(ServerPlayer player, SharedLootrConfig config) {
        if (player.connection != null && CHANNEL.isRemotePresent(player.connection.connection)) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), ConfigSyncMessage.fromConfig(config));
        }
    }

    public record ConfigSyncMessage(byte modeOrdinal, boolean soloPlayersSharePool) {
        static ConfigSyncMessage fromConfig(SharedLootrConfig config) {
            return new ConfigSyncMessage((byte) config.sharingMode().ordinal(), config.soloPlayersSharePool());
        }

        static void encode(ConfigSyncMessage msg, FriendlyByteBuf buf) {
            buf.writeByte(msg.modeOrdinal);
            buf.writeBoolean(msg.soloPlayersSharePool);
        }

        static ConfigSyncMessage decode(FriendlyByteBuf buf) {
            return new ConfigSyncMessage(buf.readByte(), buf.readBoolean());
        }

        static void handle(ConfigSyncMessage msg, Supplier<NetworkEvent.Context> ctxSupplier) {
            NetworkEvent.Context ctx = ctxSupplier.get();
            ctx.enqueueWork(() -> SharedLootrConfig.applyRemoteOverride(
                    SharingMode.fromOrdinal(msg.modeOrdinal),
                    msg.soloPlayersSharePool));
            ctx.setPacketHandled(true);
        }
    }
}
