package feca.mixin.block;

import feca.function.block.PotBreakingDropMode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntity.class)
public class PotBreakingDropMode_BlockEntityMixin {
    // 罐内内容由 BlockEntity.preRemoveSideEffects ->
    // Containers.dropContents 掉落 (DecoratedPotBlockEntity 实现了单格容器），所以在这里拦。
    @Inject(method = "preRemoveSideEffects", at = @At("HEAD"), cancellable = true)
    private void preRemoveSideEffects(BlockPos pos, BlockState state, CallbackInfo ci) {
        if (PotBreakingDropMode.shouldSuppressContent((BlockEntity)(Object)this, state)) {
            ci.cancel();
        }
    }
}
