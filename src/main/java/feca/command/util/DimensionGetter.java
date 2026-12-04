package feca.command.util;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.NonNull;

public interface DimensionGetter {
    ResourceKey<Level> getDimension(@NonNull CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException;

    DimensionGetter FROM_EXECUTOR = new DimensionGetter() {
        private static final SimpleCommandExceptionType ERROR_NOT_PLAYER = new SimpleCommandExceptionType(() -> {
            return Component.translatable("feca.msg.cmd.observerFreezeAreas.getDimensionFromExectorFail").getString();
        });

        @Override
        public @NonNull ResourceKey<Level> getDimension(@NonNull CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
            // 不要！不要！不要！关闭 level
            // noinspection resource
            return PlayerExecutor.tryGetPlayer(ctx)
                    .map(player -> player.level().dimension())
                    .orElseThrow(ERROR_NOT_PLAYER::create);
        }
    };
}
