package dev.rinchan.sharedlootr.mixin.client;

import dev.rinchan.sharedlootr.pool.PlayerPoolResolver;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.zestyblaze.lootr.block.entities.LootrBarrelBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LootrBarrelBlockEntity.class)
public abstract class FabricBarrelOpenedConsumerMixin {
    @ModifyArg(
            method = "getRenderAttachmentData",
            at = @At(value = "INVOKE", target = "Ljava/util/Set;contains(Ljava/lang/Object;)Z", remap = false),
            index = 0,
            require = 1,
            remap = false
    )
    private Object sharedLootr$readSharedOpened(Object ignoredPlayer) {
        return PlayerPoolResolver.resolveClient(Minecraft.getInstance().player);
    }

    @Inject(method = "load(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("TAIL"))
    private void sharedLootr$refreshBarrelVisual(CompoundTag tag, CallbackInfo ci) {
        LootrBarrelBlockEntity self = (LootrBarrelBlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level != null && level.isClientSide()) {
            BlockState state = self.getBlockState();
            level.sendBlockUpdated(self.getBlockPos(), state, state, 8);
        }
    }
}
