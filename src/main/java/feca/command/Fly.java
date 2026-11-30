package feca.command;

import carpet.utils.CommandHelper;
import com.mojang.brigadier.context.CommandContext;
import feca.FeCA;
import feca.command.util.CommandResult;
import feca.command.util.PlayerExecutor;
import feca.function.command.CommandFly;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

public class Fly {
    static {
        FeCA.Callback.INITIALIZE.register(() -> {
            interface FlyableSetter {
                static void setFlyable(CommandContext<CommandSourceStack> ctx, Player player, boolean flyable) {
                    if (CommandFly.setFlyable(player, flyable)) {
                        ctx.getSource().sendSuccess(() -> Component.translatable("feca.msg.cmd.fly.enabled"), false);
                    } else {
                        ctx.getSource().sendSuccess(() -> Component.translatable("feca.msg.cmd.fly.disabled"), false);
                    }
                }
            }

            CommandRegistrationCallback.EVENT.register((dispatcher, _, _) -> {
                dispatcher.register(Commands.literal("fly")
                        .requires(stack -> CommandHelper.canUseCommand(stack, CommandFly.getOption()))
                        .executes(PlayerExecutor.requireExecByPlayer((ctx, player) -> {
                            FlyableSetter.setFlyable(ctx, player, !CommandFly.isFlyable(player));
                            return CommandResult.SUCCESS;
                        }))
                        .then(Commands.literal("enable")
                                .executes(PlayerExecutor.requireExecByPlayer((ctx, player) -> {
                                    FlyableSetter.setFlyable(ctx, player, true);
                                    return CommandResult.SUCCESS;
                                }))
                        )
                        .then(Commands.literal("disable")
                                .executes(PlayerExecutor.requireExecByPlayer((ctx, player) -> {
                                    FlyableSetter.setFlyable(ctx, player, false);
                                    return CommandResult.SUCCESS;
                                }))
                        )
                );
            });
        });
    }
}
