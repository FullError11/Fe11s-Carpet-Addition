package feca.mixin.command;

import feca.FeCA;
import feca.function.command.CommandEndPortalTPRedirect;
import feca.util.mixin.TPCustomTarget;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.block.entity.TheEndPortalBlockEntity;
import net.minecraft.world.level.levelgen.feature.EndPlatformFeature;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

@Mixin(EndPortalBlock.class)
public class CommandEndPortalTPRedirect_EndPortalBlockMixin {
    @Inject(method = "getPortalDestination", at = @At("HEAD"), cancellable = true)
    private void getPortalDestination(
            @NonNull ServerLevel currentLevel,
            Entity entity,
            BlockPos portalEntryPos,
            CallbackInfoReturnable<TeleportTransition> cir
    ) {
        if (!CommandEndPortalTPRedirect.isEnabled()) return;

        final var blockEntity = currentLevel.getBlockEntity(portalEntryPos);
        if (!(blockEntity instanceof TheEndPortalBlockEntity theEndPortalBlockEntity)) return;

        final var currentDimension = currentLevel.dimension();
        final var spawnBlockPos = ((TPCustomTarget.Getter) theEndPortalBlockEntity)
                .feca$getTPCustomTarget().targetAt(currentDimension, portalEntryPos);
        if (spawnBlockPos == null) {
            FeCA.LOGGER.debug("[EndPortalTPRedirect] PortalPos={} has not TargetPos", portalEntryPos);
            return;
        }

        final var respawnData       = currentLevel.getRespawnData();
        final var fromEnd           = currentDimension == Level.END;
        final var newDimension      = fromEnd ? respawnData.dimension() : Level.END;
        final var newLevel          = currentLevel.getServer().getLevel(newDimension);

        // 遵循原版行为
        if (newLevel == null) {
            FeCA.LOGGER.error("[EndPortalTPRedirect] New Level is null");
            cir.setReturnValue(null);
            return;
        }

        Vec3 spawnPos = Vec3.atBottomCenterOf(spawnBlockPos);
        final float yRot;
        final float xRot;
        Set<Relative> relatives;
        if (!fromEnd) {
            EndPlatformFeature.createEndPlatform(newLevel, BlockPos.containing(spawnPos).below(), true);
            yRot = Direction.WEST.toYRot();
            xRot = 0.0F;
            relatives = Relative.union(Relative.DELTA, Set.of(Relative.X_ROT));
            if (entity instanceof ServerPlayer) {
                spawnPos = spawnPos.subtract(0.0F, 1.0F, 0.0F);
            }
        } else {
            yRot = respawnData.yaw();
            xRot = respawnData.pitch();
            relatives = Relative.union(Relative.DELTA, Relative.ROTATION);
        }

        cir.setReturnValue(new TeleportTransition(
                newLevel, spawnPos, Vec3.ZERO, yRot, xRot, relatives,
                TeleportTransition.PLAY_PORTAL_SOUND.then(TeleportTransition.PLACE_PORTAL_TICKET)
        ));
    }


}
