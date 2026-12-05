package dev.rinchan.sharedlootr.mixin;

import dev.rinchan.sharedlootr.pool.PlayerPoolResolver;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.zestyblaze.lootr.network.NetworkConstants;
import net.zestyblaze.lootr.util.ChestUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.LinkedHashSet;
import java.util.UUID;

@Mixin(value = ChestUtil.class, remap = false)
public abstract class FabricOpenedProjectionMixin {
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

    @Redirect(
            method = "handleLootCartSneak",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/zestyblaze/lootr/network/NetworkConstants;sendCloseCart(ILnet/minecraft/server/level/ServerPlayer;)V",
                    remap = false
            ),
            require = 1,
            remap = false
    )
    private static void sharedLootr$broadcastCartClose(int entityId, ServerPlayer player) {
        UUID openerPool = PlayerPoolResolver.resolveServer(player);
        LinkedHashSet<ServerPlayer> recipients = new LinkedHashSet<>();
        Entity entity = player.level().getEntity(entityId);
        if (entity != null) {
            recipients.addAll(PlayerLookup.tracking(entity));
        }
        recipients.add(player);
        for (ServerPlayer recipient : recipients) {
            if (openerPool.equals(PlayerPoolResolver.resolveServer(recipient))) {
                NetworkConstants.sendCloseCart(entityId, recipient);
            }
        }
    }
}
