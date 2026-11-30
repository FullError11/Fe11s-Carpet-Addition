package feca.mixin.world;

import feca.function.world.SuppressNetherPortalRandomTick;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NetherPortalBlock.class)
public class SuppressNetherPortalRandomTick_NetherPortalBlockMixin {
    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void randomTick(BlockState state, @NonNull ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (SuppressNetherPortalRandomTick.shouldSuppress(level.dimension(), pos)) {
            ci.cancel();
        }
    }
}
