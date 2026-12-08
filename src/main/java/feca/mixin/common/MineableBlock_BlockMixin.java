package feca.mixin.common;

import feca.registry.MineableBlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Block.class)
public class MineableBlock_BlockMixin {
    @Inject(method = "playerDestroy", at = @At("HEAD"), cancellable = true)
    private void onPlayerDestroy(
            Level level, Player player, BlockPos pos, @NonNull BlockState state, BlockEntity blockEntity, ItemStack destroyedWith,
            CallbackInfo ci
    ) {
        final var block = state.getBlock();

        if (MineableBlockRegistry.getOption(block).mineable(level, destroyedWith)) {
            if (state.requiresCorrectToolForDrops() && !destroyedWith.isCorrectToolForDrops(state)) {
                return;
            }

            Block.popResource(level, pos, state.getBlock().asItem().getDefaultInstance());
            ci.cancel();
        }
    }
}
