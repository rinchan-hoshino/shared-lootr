package dev.rinchan.sharedlootr.network;

import dev.rinchan.sharedlootr.SharedLootr;
import dev.rinchan.sharedlootr.config.SharedLootrConfig;
import dev.rinchan.sharedlootr.config.SharingMode;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Compact 2-byte S2C payload synchronizing the server's effective {@link SharedLootrConfig}
 * to clients on Minecraft 1.21.1 (Fabric &amp; NeoForge).
 */
public record ConfigSyncPayload(byte modeOrdinal, boolean soloPlayersSharePool) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ConfigSyncPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(SharedLootr.MOD_ID, "config_sync"));

    public static final StreamCodec<FriendlyByteBuf, ConfigSyncPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeByte(payload.modeOrdinal);
                buf.writeBoolean(payload.soloPlayersSharePool);
            },
            buf -> new ConfigSyncPayload(buf.readByte(), buf.readBoolean())
    );

    public static ConfigSyncPayload fromConfig(SharedLootrConfig config) {
        return new ConfigSyncPayload((byte) config.sharingMode().ordinal(), config.soloPlayersSharePool());
    }

    public SharingMode sharingMode() {
        return SharingMode.fromOrdinal(this.modeOrdinal);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
