package feca.mixin.common;

import feca.FeCA;
import feca.function.common.CobbleGenCustomBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.LavaFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LavaFluid.class)
public abstract class CobbleGenCustomBlock_LavaFluidMixin {
    @Redirect(method = "spreadTo", at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/LevelAccessor;"
                    + "setBlock("
                        + "Lnet/minecraft/core/BlockPos;"
                        + "Lnet/minecraft/world/level/block/state/BlockState;"
                        + "I"
                    + ")Z"
    ))
    private boolean setBlockRedirect(LevelAccessor instance, BlockPos pos, BlockState state, int flags) {
        if (instance instanceof Level world) {
            for (var data : CobbleGenCustomBlock.get(world.dimension())) {
                if (data.predicate().test(pos)) {
                    return instance.setBlock(pos, data.downBlock().defaultBlockState(), 3);
                }
            }
        } else {
            FeCA.LOGGER.error("LavaFluid.spreadTo(LevelAccessor.setBlock): LevelAccessor is not Level");
        }

        // raw
        return instance.setBlock(pos, state, flags);
    }
}
