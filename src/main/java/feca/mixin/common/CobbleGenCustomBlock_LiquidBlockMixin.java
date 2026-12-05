package feca.mixin.common;

import feca.function.common.CobbleGenCustomBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LiquidBlock.class)
public class CobbleGenCustomBlock_LiquidBlockMixin {
    @Redirect(method = "shouldSpreadLiquid", at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"
    ))
    private boolean shouldSpreadLiquidRedirect(@NonNull Level instance, BlockPos pos, BlockState blockState) {
        for (var data : CobbleGenCustomBlock.get(instance.dimension())) {
            if (data.predicate().test(pos)) {
                return instance.setBlockAndUpdate(pos, data.defaultBlock().defaultBlockState());
            }
        }

        // raw
        return instance.setBlockAndUpdate(pos, blockState);
    }
}
