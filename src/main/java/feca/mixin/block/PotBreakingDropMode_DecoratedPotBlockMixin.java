package feca.mixin.block;

import feca.function.block.PotBreakingDropMode;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DecoratedPotBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(DecoratedPotBlock.class)
public class PotBreakingDropMode_DecoratedPotBlockMixin {
    @Inject(method = "getDrops", at = @At("HEAD"), cancellable = true)
    private void getDrops(BlockState state, LootParams.Builder params, CallbackInfoReturnable<List<ItemStack>> cir) {
        if (PotBreakingDropMode.shouldSuppressShardDrops(state)) {
            cir.setReturnValue(List.of());
        }
    }
}
