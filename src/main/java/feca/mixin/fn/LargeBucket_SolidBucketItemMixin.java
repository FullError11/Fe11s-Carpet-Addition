package feca.mixin.fn;

import feca.function.fn.LargeBucket;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.SolidBucketItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SolidBucketItem.class)
public abstract class LargeBucket_SolidBucketItemMixin extends BlockItem {
    private LargeBucket_SolidBucketItemMixin(Block block, Properties properties) {
        super(block, properties);
    }

    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void useOn(@NonNull UseOnContext context, @NonNull CallbackInfoReturnable<InteractionResult> cir) {
        LargeBucket.useOnIfEnabled(context, (SolidBucketItem)(Object)this, super::useOn).ifPresent(cir::setReturnValue);
    }
}


