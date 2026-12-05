package dev.rinchan.sharedlootr.mixin;

import dev.rinchan.sharedlootr.pool.PlayerPoolResolver;
import noobanidus.mods.lootr.entity.LootrChestMinecartEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.UUID;

@Mixin(value = LootrChestMinecartEntity.class, remap = false)
public abstract class ForgeMinecartOpenerProjectionMixin {
    @ModifyArg(
            method = "addOpener(Lnet/minecraft/world/entity/player/Player;)V",
            at = @At(value = "INVOKE", target = "Ljava/util/Set;add(Ljava/lang/Object;)Z", remap = false),
            index = 0,
            require = 1,
            remap = false
    )
    private Object sharedLootr$projectMinecartOpener(Object owner) {
        return PlayerPoolResolver.resolveServerByUuid(owner instanceof UUID uuid ? uuid : null);
    }
}
