package feca.command;

import carpet.utils.CommandHelper;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import feca.FeCA;
import feca.command.argument.BlockPosArgument;
import feca.command.argument.DimensionArgument;
import feca.command.argument.IntegerArgument;
import feca.command.argument.StringArgument;
import feca.command.util.DimensionGetter;
import feca.command.util.PlayerExecutor;
import feca.function.command.CommandEndPortalTPRedirect;
import feca.function.command.CommandEndPortalTPRedirect.Data;
import feca.util.ChatPaginator;
import feca.util.PhysUtils;
import feca.util.PlayerUtils;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.function.Function;
import java.util.function.IntFunction;

import static feca.command.util.CommandResult.FAILURE;
import static feca.command.util.CommandResult.SUCCESS;
import static feca.function.command.CommandEndPortalTPRedirect.DIMENSION_MAP;
import static feca.util.ComponentUtils.AABB2Component;

public class EndPortalTPRedirect {
    static {
        FeCA.Callback.INITIALIZE.register(() -> {
            CommandRegistrationCallback.EVENT.register((dispatcher, _, _) -> {
                dispatcher.register(Commands.literal("endPortalTPRedirect")
                        .requires(ctx -> CommandHelper.canUseCommand(ctx, CommandEndPortalTPRedirect.getOption()))
                        .then(SubCommands.add())
                        .then(SubCommands.remove())
                        .then(SubCommands.list())
                );
            });
        });
    }

    public static final int LIST_PAGE_ITEMS = 10;

    @Contract(pure = true)
    public static ChatPaginator.@NonNull Item2ComponentCaster<Data> getAABB2ComponentCaster(ResourceKey<Level> dimension) {
        return (data, index) -> {
            var poss = PhysUtils.intAABBToBlockPoss(data.area());

            var result = Component.empty()
                    .append(Component.literal(String.format("[%d] ", index)).withColor(TextColor.GRAY))
                    .append(AABB2Component(poss))
                    .append(Component.literal(" -> ").withStyle(ChatFormatting.GRAY))
                    .append(PhysUtils.blockPosToSignedComponent(data.target(), TextColor.GREEN));

            if (data.hasName()) {
                var name = data.name();
                var msg = Component.literal(name).withStyle(style -> style
                        .withItalic(true)
                        .withHoverEvent(new HoverEvent.ShowText(Component.translatable("feca.msg.common.copyToClipboard")))
                        .withClickEvent(new ClickEvent.CopyToClipboard(name))
                );
                result.append("(").append(msg).append(")");
            }

            var remove = Component.translatable("feca.msg.cmd.endPortalTPRedirect.list.fns.remove").withStyle(style -> {
                var removeCmd = String.format("/endPortalTPRedirect remove %s area %s %s",
                        dimension.identifier(),
                        PhysUtils.blockPosToString(poss.getFirst()),
                        PhysUtils.blockPosToString(poss.getSecond())
                );
                return style.withColor(ChatFormatting.RED)
                        .withHoverEvent(new HoverEvent.ShowText(Component.translatable("feca.msg.common.enterCommand")))
                        .withClickEvent(new ClickEvent.SuggestCommand(removeCmd));
            });
            result.append("  [").append(remove).append("]");

            return result;
        };
    }

    @Contract(pure = true)
    public static @NonNull IntFunction<String> getJumpPageCommandCreator(ResourceKey<Level> dimension) {
        return pageIndex -> String.format("/endPortalTPRedirect list %s %d",
                dimension.identifier(), SubCommands.index2number(pageIndex));
    }

    static class SubCommands {
        static ArgumentBuilder<CommandSourceStack, ?> add() {
            class ExecutorCreator {
                @Contract(pure = true)
                static @NonNull Command<CommandSourceStack> create(DimensionGetter dimensionGetter, AreaNameGetter nameGetter) {
                    return ctx -> {
                        var dimension = dimensionGetter.getDimension(ctx);
                        var area = getAABB(ctx);
                        var name = nameGetter.get(ctx);
                        var target = Arguments.TARGET_POS.get(ctx);

                        var dimensionStr = dimension.identifier().toString();
                        var areaMsg = AABB2Component(area);
                        var targetMsg = PhysUtils.blockPosToSignedComponent(target, TextColor.GREEN);

                        if (DIMENSION_MAP.add(dimension, name == null
                                ? Data.unnamed(area, target)
                                : new Data(name, area, target))) {
                            FeCA.LOGGER.info("Add EndPortalTPRedirect {}:{} -> {}", dimensionStr, areaMsg.getString(), target);
                            ctx.getSource().sendSuccess(() -> Component.translatable(
                                    "feca.msg.cmd.endPortalTPRedirect.add.succ", dimensionStr, areaMsg, targetMsg), true);
                            return SUCCESS;
                        }

                        FeCA.LOGGER.info("Failed to add EndPortalTPRedirect {}:{} -> {}", dimensionStr, areaMsg.getString(), target);
                        ctx.getSource().sendFailure(Component.translatable("feca.msg.cmd.endPortalTPRedirect.add.fail"));
                        return FAILURE;
                    };
                }
            }

            final Function<DimensionGetter, ArgumentBuilder<CommandSourceStack, ?>> requireAreaAndExec = dimensionGetter ->
                    Arguments.POS1.require().then(Arguments.POS2.require()
                            .then(Arguments.TARGET_POS.require()
                                    .executes(ExecutorCreator.create(dimensionGetter, AreaNameGetter.UNNAMED))
                                    .then(Arguments.AREA_NAME.require()
                                            .executes(ExecutorCreator.create(dimensionGetter, AreaNameGetter.FROM_ARGUMENT))
                                    )
                            )
                    );

            return Commands.literal("add")
                    .then(Arguments.DIMENSION.require()
                            .then(requireAreaAndExec.apply(GET_DIMENSION_FROM_ARGUMENT))
                    )
                    .then(requireAreaAndExec.apply(DimensionGetter.FROM_EXECUTOR));
        }

        static ArgumentBuilder<CommandSourceStack, ?> remove() {
            final Function<DimensionGetter, ArgumentBuilder<CommandSourceStack, ?>> removeByArea = dimensionGetter ->
                    Arguments.POS1.require().then(Arguments.POS2.require()
                            .executes(ctx -> {
                                var dimension = dimensionGetter.getDimension(ctx);
                                var area = getAABB(ctx);

                                var dimensionStr = dimension.identifier().toString();
                                var areaMsg = AABB2Component(area);

                                var entry = DIMENSION_MAP.getEntryNullable(dimension);
                                if (entry != null) {
                                    var removed = entry.modify(storage ->
                                            ((CommandEndPortalTPRedirect.TPCustomTargetMap) storage).removeByArea(area));
                                    if (removed) {
                                        FeCA.LOGGER.info("Remove EndPortalTPRedirect {}:{}", dimensionStr, areaMsg.getString());
                                        ctx.getSource().sendSuccess(() -> Component.translatable(
                                                "feca.msg.cmd.endPortalTPRedirect.remove.area.succ", dimensionStr, areaMsg), true);
                                        return SUCCESS;
                                    }
                                }

                                ctx.getSource().sendFailure(Component.translatable(
                                        "feca.msg.cmd.endPortalTPRedirect.remove.area.fail"));
                                return FAILURE;
                            })
                    );

            final Function<DimensionGetter, ArgumentBuilder<CommandSourceStack, ?>> removeAll = dimensionGetter ->
                    Commands.literal("all").executes(ctx -> {
                        var dimension = dimensionGetter.getDimension(ctx);
                        var dimensionStr = dimension.identifier().toString();

                        var entry = DIMENSION_MAP.getEntryNullable(dimension);
                        if (entry == null || entry.isEmpty()) {
                            ctx.getSource().sendFailure(Component.translatable(
                                    "feca.msg.cmd.endPortalTPRedirect.remove.all.fail", dimensionStr));
                            return FAILURE;
                        }

                        entry.clear();
                        FeCA.LOGGER.info("remove all EndPortalTPRedirect at {}", dimensionStr);
                        ctx.getSource().sendSuccess(() -> Component.translatable(
                                "feca.msg.cmd.endPortalTPRedirect.remove.all.succ", dimensionStr), true);
                        return SUCCESS;
                    });

            final Function<DimensionGetter, ArgumentBuilder<CommandSourceStack, ?>> removeNamed = dimensionGetter ->
                    Commands.literal("name").then(Arguments.AREA_NAME.require()
                            .suggests((context, builder) -> {
                                var dimension = dimensionGetter.getDimension(context);
                                var names = DIMENSION_MAP.tryGetEntry(dimension)
                                        .map(entry -> entry.access(o -> ((CommandEndPortalTPRedirect.TPCustomTargetMap) o).names()))
                                        .orElse(null);
                                if (names == null) return builder.buildFuture();
                                return SharedSuggestionProvider.suggest(names, builder);
                            })
                            .executes(ctx -> {
                                var dimension = dimensionGetter.getDimension(ctx);
                                var name = AreaNameGetter.FROM_ARGUMENT.get(ctx);
                                assert name != null;

                                var dimensionStr = dimension.identifier().toString();
                                var entry = DIMENSION_MAP.getEntryNullable(dimension);
                                if (entry != null) {
                                    var removed = entry.modify(storage ->
                                            ((CommandEndPortalTPRedirect.TPCustomTargetMap) storage).removeByName(name));
                                    if (removed != null) {
                                        FeCA.LOGGER.info("remove name={}({}) EndPortalTPRedirect at {}", name, removed.area(), dimensionStr);
                                        ctx.getSource().sendSuccess(() -> Component.translatable(
                                                "feca.msg.cmd.endPortalTPRedirect.remove.name.succ",
                                                dimensionStr, AABB2Component(removed.area()), name), true);
                                        return SUCCESS;
                                    }
                                }

                                ctx.getSource().sendFailure(Component.translatable(
                                        "feca.msg.cmd.endPortalTPRedirect.remove.name.fail", dimensionStr, name));
                                return FAILURE;
                            })
                    );

            return Commands.literal("remove")
                    .then(Commands.literal("here").executes(PlayerExecutor.requireExecByPlayer((ctx, player) -> {
                        // noinspection resource
                        var dimension = player.level().dimension();
                        var pos = PlayerUtils.getPos(player);
                        var src = ctx.getSource();

                        var entry = DIMENSION_MAP.getEntryNullable(dimension);
                        if (entry == null) {
                            src.sendFailure(Component.translatable(
                                    "feca.msg.cmd.endPortalTPRedirect.remove.here.nonItem"));
                            return FAILURE;
                        }

                        var removed = entry.modify(storage ->
                                ((CommandEndPortalTPRedirect.TPCustomTargetMap) storage).removeHasPosition(pos));
                        if (removed <= 0) {
                            src.sendFailure(Component.translatable(
                                    "feca.msg.cmd.endPortalTPRedirect.remove.here.nonItem"));
                            return FAILURE;
                        }

                        src.sendSuccess(() -> Component.translatable(
                                "feca.msg.cmd.endPortalTPRedirect.remove.here.succ", removed), true);
                        return SUCCESS;
                    })))
                    .then(Arguments.DIMENSION.require()
                            .then(removeByArea.apply(GET_DIMENSION_FROM_ARGUMENT))
                            .then(removeAll.apply(GET_DIMENSION_FROM_ARGUMENT))
                            .then(removeNamed.apply(GET_DIMENSION_FROM_ARGUMENT))
                    )
                    .then(removeByArea.apply(DimensionGetter.FROM_EXECUTOR))
                    .then(removeAll.apply(DimensionGetter.FROM_EXECUTOR))
                    .then(removeNamed.apply(DimensionGetter.FROM_EXECUTOR));
        }

        static ArgumentBuilder<CommandSourceStack, ?> list() {
            interface PageNumberGetter {
                int get(CommandContext<CommandSourceStack> context) throws CommandSyntaxException;

                PageNumberGetter USE_DEFAULT = _ -> 1;
                PageNumberGetter FROM_ARGUMENT = Arguments.PAGE_NUMBER::get;
            }

            class ExecutorCreator {
                @Contract(pure = true)
                static @NonNull Command<CommandSourceStack> create(DimensionGetter dimensionGetter, PageNumberGetter pageNumberGetter) {
                    return context -> {
                        var dimension = dimensionGetter.getDimension(context);
                        var dimensionStr = dimension.identifier().toString();

                        var entry = DIMENSION_MAP.getEntry(dimension);
                        if (entry.isEmpty()) {
                            context.getSource().sendFailure(Component.translatable(
                                    "feca.msg.cmd.endPortalTPRedirect.list.nonAreas", dimensionStr));
                            return FAILURE;
                        }

                        final int pageNumber = pageNumberGetter.get(context);
                        final int pageIndex = number2index(pageNumber);

                        return entry.CHAT_PAGES.useRInt(pages -> {
                            if (!pages.hasPages(pageIndex)) {
                                var maxPages = entry.CHAT_PAGES.useRInt(ChatPaginator.ChatPages::pages);
                                context.getSource().sendFailure(Component.translatable(
                                        "feca.msg.common.pageNumberOutOfRange", pageNumber, 1, maxPages));
                                return FAILURE;
                            }

                            var msg = Component.empty();
                            msg.append("=== ");
                            msg.append(Component.literal("EndPortalTPRedirect").withStyle(ChatFormatting.YELLOW));
                            msg.append(" @ ");
                            msg.append(Component.literal(dimensionStr).withStyle(ChatFormatting.AQUA));
                            msg.append(" ===\n");
                            msg.append(pages.pageComponent(pageIndex));

                            context.getSource().sendSystemMessage(msg);
                            return SUCCESS;
                        });
                    };
                }
            }

            return Commands.literal("list")
                    .executes(ExecutorCreator.create(DimensionGetter.FROM_EXECUTOR, PageNumberGetter.USE_DEFAULT))
                    .then(Arguments.PAGE_NUMBER.require()
                            .executes(ExecutorCreator.create(DimensionGetter.FROM_EXECUTOR, PageNumberGetter.FROM_ARGUMENT))
                    )
                    .then(Arguments.DIMENSION.require()
                            .executes(ExecutorCreator.create(GET_DIMENSION_FROM_ARGUMENT, PageNumberGetter.USE_DEFAULT))
                            .then(Arguments.PAGE_NUMBER.require()
                                    .executes(ExecutorCreator.create(GET_DIMENSION_FROM_ARGUMENT, PageNumberGetter.FROM_ARGUMENT))
                            )
                    );
        }

        // ============================== UTILS ==============================

        private interface Arguments {
            BlockPosArgument POS1 = new BlockPosArgument("pos1");
            BlockPosArgument POS2 = new BlockPosArgument("pos2");
            BlockPosArgument TARGET_POS = new BlockPosArgument("target_pos");
            IntegerArgument PAGE_NUMBER = IntegerArgument.withMin("page_number", 1);
            StringArgument AREA_NAME = new StringArgument("name");
            DimensionArgument DIMENSION = new EndOnlyDimensionArgument("dimension");
        }

        /// 末地传送门只在主世界与末地之间起效，其它维度用它没有意义
        private static final class EndOnlyDimensionArgument extends DimensionArgument {
            private static final SimpleCommandExceptionType ERROR_ILLEGAL_DIMENSION =
                    new SimpleCommandExceptionType(Component.translatable("feca.msg.cmd.endPortalTPRedirect.illegalDimension"));

            private EndOnlyDimensionArgument(String name) {
                super(name);
            }

            @Override
            public @NonNull ServerLevel get(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
                final var level = super.get(ctx);
                final var dimension = level.dimension();
                if (dimension != Level.OVERWORLD && dimension != Level.END) {
                    throw ERROR_ILLEGAL_DIMENSION.create();
                }
                return level;
            }

            @Override
            public @NonNull ResourceKey<Level> getAsDimension(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
                return get(ctx).dimension();
            }
        }

        private static @NonNull AABB getAABB(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
            return AABB.encapsulatingFullBlocks(Arguments.POS1.get(context), Arguments.POS2.get(context));
        }

        static int number2index(int number) { return number - 1; }
        static int index2number(int index) { return index + 1; }

        static final DimensionGetter GET_DIMENSION_FROM_ARGUMENT = Arguments.DIMENSION::getAsDimension;

        @FunctionalInterface
        private interface AreaNameGetter {
            @Nullable String get(@NonNull CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException;

            AreaNameGetter UNNAMED = _ -> null;
            AreaNameGetter FROM_ARGUMENT = Arguments.AREA_NAME::get;
        }
    }
}
