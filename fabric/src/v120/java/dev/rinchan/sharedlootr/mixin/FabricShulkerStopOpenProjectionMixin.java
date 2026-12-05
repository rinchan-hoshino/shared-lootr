package dev.rinchan.sharedlootr.mixin;

import dev.rinchan.sharedlootr.pool.PlayerPoolResolver;
import net.zestyblaze.lootr.block.entities.LootrShulkerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.UUID;

@Mixin(LootrShulkerBlockEntity.class)
public abstract class FabricShulkerStopOpenProjectionMixin {
    @ModifyArg(
            method = "stopOpen(Lnet/minecraft/world/entity/player/Player;)V",
            at = @At(value = "INVOKE", target = "Ljava/util/Set;add(Ljava/lang/Object;)Z", remap = false),
            index = 0,
            require = 1
    )
    private Object sharedLootr$projectShulkerOpener(Object owner) {
        return PlayerPoolResolver.resolveServerByUuid(owner instanceof UUID uuid ? uuid : null);
    }
}
