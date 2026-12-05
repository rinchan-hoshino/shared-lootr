package dev.rinchan.sharedlootr.mixin;

import dev.rinchan.sharedlootr.config.SharedLootrConfig;
import dev.rinchan.sharedlootr.config.SharingMode;
import dev.rinchan.sharedlootr.pool.PlayerPoolResolver;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import noobanidus.mods.lootr.entity.LootrChestMinecartEntity;
import noobanidus.mods.lootr.network.CloseCart;
import noobanidus.mods.lootr.network.PacketHandler;
import noobanidus.mods.lootr.util.ChestUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(value = ChestUtil.class, remap = false)
public abstract class ForgeOpenedProjectionMixin {
    private static final double BROADCAST_RANGE_SQR = 128.0 * 128.0;

    @ModifyArg(
            method = "addOpener",
            at = @At(value = "INVOKE", target = "Ljava/util/Set;add(Ljava/lang/Object;)Z", remap = false),
            index = 0,
            require = 1,
            remap = false
    )
    private static Object sharedLootr$projectSharedOpened(Object owner) {
        return PlayerPoolResolver.resolveServerByUuid(owner instanceof UUID uuid ? uuid : null);
    }

    @ModifyArg(
            method = "handleLootSneak",
            at = @At(value = "INVOKE", target = "Ljava/util/Set;remove(Ljava/lang/Object;)Z", remap = false),
            index = 0,
            require = 1,
            remap = false
    )
    private static Object sharedLootr$projectSneakRemove(Object owner) {
        return PlayerPoolResolver.resolveServerByUuid(owner instanceof UUID uuid ? uuid : null);
    }

    @ModifyArg(
            method = "handleLootCartSneak",
            at = @At(value = "INVOKE", target = "Ljava/util/Set;remove(Ljava/lang/Object;)Z", remap = false),
            index = 0,
            require = 1,
            remap = false
    )
    private static Object sharedLootr$projectCartSneakRemove(Object owner) {
        return PlayerPoolResolver.resolveServerByUuid(owner instanceof UUID uuid ? uuid : null);
    }

    @Inject(
            method = "handleLootCartSneak",
            at = @At(
                    value = "INVOKE",
                    target = "Lnoobanidus/mods/lootr/network/PacketHandler;sendInternal(Lnet/minecraftforge/network/PacketDistributor$PacketTarget;Ljava/lang/Object;)V",
                    remap = false
            ),
            cancellable = true,
            require = 1,
            remap = false
    )
    private static void sharedLootr$scopeCartCloseBroadcast(
            Level world,
            LootrChestMinecartEntity cart,
            Player player,
            CallbackInfo ci) {
        if (SharedLootrConfig.get().sharingMode() == SharingMode.GLOBAL) {
            return;
        }
        if (player instanceof ServerPlayer serverPlayer && world instanceof ServerLevel serverLevel) {
            UUID openerPool = PlayerPoolResolver.resolveServer(serverPlayer);
            CloseCart packet = new CloseCart(cart.getId());
            for (ServerPlayer recipient : serverLevel.players()) {
                if ((recipient == serverPlayer || recipient.distanceToSqr(cart) <= BROADCAST_RANGE_SQR)
                        && openerPool.equals(PlayerPoolResolver.resolveServer(recipient))) {
                    PacketHandler.sendToInternal(packet, recipient);
                }
            }
            ci.cancel();
        }
    }
}
