package feca.mixin.entity;

import feca.function.entity.WitherIgnorePlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public class WitherIgnorePlayer_MobMixin {
    @Inject(method = "canAttack", at = @At("HEAD"), cancellable = true)
    private void beforeCanAttack(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if (WitherIgnorePlayer.shouldIgnore((Mob)(Object)this, target)) {
            cir.setReturnValue(false);
        }
    }
}
