package feca.mixin.command;

import feca.util.mixin.TPCustomTarget;
import net.minecraft.world.level.block.entity.TheEndPortalBlockEntity;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(TheEndPortalBlockEntity.class)
public class CommandEndPortalTPRedirect_TheEndPortalBlockEntityMixin implements TPCustomTarget.Getter {
    @Unique
    private final TPCustomTarget tpCustomTarget = new TPCustomTarget();

    @Override
    public @NonNull TPCustomTarget feca$getTPCustomTarget() {
        return tpCustomTarget;
    }
}
