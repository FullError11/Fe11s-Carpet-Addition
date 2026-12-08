package feca.mixin.block;

import feca.function.block.CopyableSapling;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SaplingBlock.class)
public class CopyableSapling_SaplingBlockMixin {
    @Inject(method = "performBonemeal", at = @At("HEAD"), cancellable = true)
    private void performBonemeal(
            @NonNull ServerLevel level, RandomSource random, @NonNull BlockPos pos, BlockState state,
            CallbackInfo ci
    ) {
        if (CopyableSapling.isEnabled()) {
            if (level.getBlockState(pos.above()).is(Blocks.OBSIDIAN)) {
                Block.popResource(level, pos, state.getBlock().asItem().getDefaultInstance());
                ci.cancel();
            }
        }
    }
}
