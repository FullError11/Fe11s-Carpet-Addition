package feca.command;

import carpet.utils.CommandHelper;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.StringRange;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import feca.FeCA;
import feca.command.argument.IntegerExpressionArgument;
import feca.command.argument.ItemArgument;
import feca.command.util.CommandResult;
import feca.command.util.PlayerExecutor;
import feca.function.infinityInventory.CommandInfinityInventoryStorePicked;
import feca.function.infinityInventory.CommandInfinityInventorySync;
import feca.function.infinityInventory.InfinityInventoryMenu;
import feca.function.util.InfinityInventoryStorage;
import feca.function.util.InfinityInventoryStorage.ItemTemplate;
import feca.network.InfinityInventoryNetworking;
import feca.util.ContainerHelper;
import feca.util.ContainerItemStackAccessor;
import feca.util.ItemUtils;
import feca.util.PlayerInventoryHelper;
import feca.registry.RuleChangeCallbackRegistry;
import feca.rule.option.CommandPermissionOptions;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.util.BooleanFunction;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import java.util.function.Function;

import static feca.function.infinityInventory.InfinityInventory.getStorage;

public class InfinityInventory {
    static {
        FeCA.Callback.INITIALIZE.register(() -> {
            CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, _) -> {
                dispatcher.register(Commands.literal("infinityInventory")
                        .requires(stack -> CommandHelper.canUseCommand(stack, feca.function.infinityInventory.InfinityInventory.getOption()))
                        .then(SubCommands.store(buildContext))
                        .then(SubCommands.storePointingContainer(buildContext))
                        .then(SubCommands.take(buildContext))
                        .then(SubCommands.takeToPointingContainer(buildContext))
                        .then(SubCommands.count(buildContext))
                        .then(SubCommands.variants(buildContext))
                        .then(SubCommands.sync())
                        .then(Commands.literal("menu")
                                .requires(_ -> InfinityInventoryMenu.isEnabled())
                                .executes(PlayerExecutor.requireExecByPlayer((_, player) -> {
                                    InfinityInventoryMenu.open(player);
                                    return CommandResult.SUCCESS;
                                }))
                        )
                        .then(SubCommands.storePicked())
                );
            });
        });

        // 规则变化后重发命令树：命令是否可见由 .requires 决定，
        // 而客户端命令树只在登录时下发，运行中修改规则需要主动刷新（否则命令会显示为红色不可用）
        RuleChangeCallbackRegistry.registerFor(feca.function.infinityInventory.InfinityInventory.class,
                (source, _, _, _) -> resendCommands(source), CommandPermissionOptions.class);
        RuleChangeCallbackRegistry.registerFor(InfinityInventoryMenu.class,
                (source, _, _, _) -> resendCommands(source), Boolean.class);
        RuleChangeCallbackRegistry.registerFor(CommandInfinityInventoryStorePicked.class,
                (source, _, _, _) -> resendCommands(source), Boolean.class);

        registerDebug();
    }

    /// 向所有在线玩家重新下发命令树（规则变化后刷新命令可见性）
    private static void resendCommands(@NonNull CommandSourceStack source) {
        var server = source.getServer();
        for (var player : server.getPlayerList().getPlayers()) {
            server.getCommands().sendCommands(player);
        }
    }

    private static class SubCommands {
        private static ArgumentBuilder<CommandSourceStack, ?> store(CommandBuildContext buildContext) {
            final Function<CountGetter, Command<CommandSourceStack>> executorCreator = countGetter ->
                    PlayerExecutor.requireExecByPlayer((ctx, player) -> {
                        var source = ctx.getSource();
                        var template = templateOf(ctx);
                        var inventory = player.getInventory();
                        var storage = getStorage(player);

                        var requested = countGetter.get(ctx, inventory, template);
                        if (!requireCountIsPositive(requested, ctx)) return CommandResult.FAILURE;

                        var hasCount = countInInventory(inventory, template);
                        var name = template.newStack(1).getHoverName();
                        if (hasCount < requested) {
                            source.sendFailure(Component.translatable(
                                    "feca.msg.cmd.infinityInventory.store.notEnough", name, requested, hasCount));
                            return CommandResult.FAILURE;
                        }

                        var remaining = requested;
                        for (var stack : inventory) {
                            if (remaining <= 0) break;
                            if (stack.isEmpty()) continue;
                            if (!template.equals(ItemTemplate.of(stack))) continue;

                            var toPush = Math.min(stack.getCount(), remaining);

                            // 先输出信息，防止 stack 被取空后显示为 `空气`
                            if (FeCA.DEBUG)
                                FeCA.LOGGER.debug("储存了 {} * {}", stack.getDisplayName(), toPush);

                            var pushed = stack.split(toPush);
                            if (!storage.push(pushed)) {
                                // 存入失败（半完成或组件被拒）：把拆出来的数量放回原槽位
                                stack.grow(pushed.getCount());
                                source.sendFailure(Component.translatable(
                                        "feca.msg.gui.infinityInventory.err.addToInvFail"));
                                return CommandResult.FAILURE;
                            }
                            remaining -= toPush;
                        }

                        source.sendSystemMessage(Component.translatable(
                                "feca.msg.cmd.infinityInventory.store.succ",
                                requested, name, storage.getCount(template)));
                        return CommandResult.SUCCESS;
                    });

            return Commands.literal("store")
                    .then(Arguments.ITEM.require(buildContext)
                            .suggests(new SuggestionProviders.InventoryItemOnly())
                            .then(Arguments.COUNT.require()
                                    .executes(executorCreator.apply(CountGetter.FROM_ARGUMENT)))
                            .then(Commands.literal("all")
                                    .executes(executorCreator.apply((_, inv, template) -> countInInventory(inv, template))))
                    )
                    .then(Commands.literal("allStackable")
                            .executes(PlayerExecutor.requireExecByPlayer((ctx, player) -> {
                                var storage = getStorage(player);
                                int pushTimes = 0;
                                for (var slot : player.getInventory().getNonEquipmentItems()) {
                                    if (slot.isStackable()) {
                                        var msg = Component.translatable(
                                                "feca.msg.cmd.infinityInventory.store.allStackable.item",
                                                slot.getDisplayName(), slot.getCount());
                                        if (storage.push(slot)) {
                                            ctx.getSource().sendSystemMessage(msg);
                                            pushTimes++;
                                        }
                                    }
                                }
                                if (pushTimes > 0) {
                                    ctx.getSource().sendSystemMessage(Component.translatable(
                                            "feca.msg.cmd.infinityInventory.store.allStackable.succ", pushTimes));
                                } else {
                                    ctx.getSource().sendFailure(Component.translatable(
                                            "feca.msg.cmd.infinityInventory.store.allStackable.fail"));
                                }
                                return CommandResult.SUCCESS;
                            }))
                    );
        }

        private static ArgumentBuilder<CommandSourceStack, ?> storePicked() {
            // 统一处理三种取值；{@code null} 表示切换
            final Function<Boolean, Command<CommandSourceStack>> executor = enabled ->
                    PlayerExecutor.requireExecByPlayer((ctx, player) -> {
                        var holder = CommandInfinityInventoryStorePicked.pickUpToStorage(player);

                        if (enabled != null) {
                            var current = holder.isEnabled();
                            if (current == enabled) {
                                ctx.getSource().sendFailure(Component.translatable(
                                        "feca.msg.cmd.infinityInventory.store.picked.already",
                                        enabled ? "enabled" : "disabled"
                                ));
                                return CommandResult.FAILURE;
                            }
                        }

                        var nowEnabled = enabled == null ? holder.toggle() : holder.setEnabled(enabled);

                        ctx.getSource().sendSuccess(() -> Component.translatable(nowEnabled
                                ? "feca.msg.cmd.infinityInventory.store.picked.enabled"
                                : "feca.msg.cmd.infinityInventory.store.picked.disabled"
                        ), false);
                        return CommandResult.SUCCESS;
                    });

            return Commands.literal("storePicked")
                    .requires(_ -> CommandInfinityInventoryStorePicked.isEnabled())
                    .executes(executor.apply(null))
                    .then(Commands.literal("enable")
                            .executes(executor.apply(true))
                    )
                    .then(Commands.literal("disable")
                            .executes(executor.apply(false))
                    );
        }
        private static ArgumentBuilder<CommandSourceStack, ?> storePointingContainer(CommandBuildContext buildContext) {
            // 存入时的条目过滤：{@code null} 表示容器内全部物品
            @FunctionalInterface
            interface FilterGetter {
                @Nullable ItemTemplate get(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException;
            }

            final Function<FilterGetter, Command<CommandSourceStack>> executorCreator = filterGetter ->
                    PlayerExecutor.requireExecByPlayer((ctx, player) -> {
                        var source = ctx.getSource();
                        var filter = filterGetter.get(ctx);

                        var container = pointingContainer(player);
                        if (container == null) {
                            source.sendFailure(Component.translatable(
                                    "feca.msg.cmd.infinityInventory.pointingContainer.none"));
                            return CommandResult.FAILURE;
                        }

                        var storage = getStorage(player);
                        var single = filter == null ? null : filter.newStack(1);
                        int storedSlots = 0;
                        int storedCount = 0;
                        int rejectedSlots = 0;

                        for (int i = 0; i < container.getContainerSize(); i++) {
                            var stack = container.getItem(i);
                            if (stack.isEmpty()) continue;
                            if (filter != null && !filter.equals(ItemTemplate.of(stack))) continue;

                            // push 可能只完成一部分（潜影盒拆包等），按实际消耗的数量计数
                            var before = stack.getCount();
                            var pushed = storage.push(stack);
                            storedCount += Math.max(0, before - Math.max(0, stack.getCount()));

                            if (!pushed) {
                                rejectedSlots++;
                                continue;
                            }

                            container.setItem(i, ItemStack.EMPTY);
                            storedSlots++;
                        }

                        container.setChanged();

                        if (rejectedSlots > 0) {
                            source.sendFailure(Component.translatable(
                                    "feca.msg.cmd.infinityInventory.storePointingContainer.rejected", rejectedSlots));
                        }

                        if (storedCount <= 0) {
                            source.sendFailure(filter == null
                                    ? Component.translatable(
                                            "feca.msg.cmd.infinityInventory.storePointingContainer.empty")
                                    : Component.translatable(
                                            "feca.msg.cmd.infinityInventory.storePointingContainer.notFound",
                                            single.getHoverName()));
                            return CommandResult.FAILURE;
                        }

                        source.sendSystemMessage(filter == null
                                ? Component.translatable(
                                        "feca.msg.cmd.infinityInventory.storePointingContainer.succ",
                                        storedCount, storedSlots)
                                : Component.translatable(
                                        "feca.msg.cmd.infinityInventory.storePointingContainer.succTemplate",
                                        storedCount, single.getHoverName(), storage.getCount(filter)));
                        return CommandResult.SUCCESS;
                    });

            return Commands.literal("storePointingContainer")
                    .then(Commands.literal("all")
                            .executes(executorCreator.apply(_ -> null))
                    )
                    .then(Arguments.ITEM.require(buildContext)
                            .suggests(new SuggestionProviders.InventoryItemPriority(Arguments.ITEM.argumentType(buildContext)))
                            .executes(executorCreator.apply(InfinityInventory::templateOf))
                    );
        }
        private static ArgumentBuilder<CommandSourceStack, ?> take(CommandBuildContext buildContext) {
            interface ExecutorCreator {
                @Contract(pure = true)
                static @NonNull Command<CommandSourceStack> create(CountGetter countGetter, boolean doBest, boolean boxed) {
                    return PlayerExecutor.requireExecByPlayer((ctx, player) -> {
                        var template = templateOf(ctx);
                        var inventory = player.getInventory();
                        var storage = getStorage(player);

                        if (boxed) {
                            final var boxCount = doBest ? 0 : countGetter.get(ctx, inventory, template);
                            return takeBoxed(ctx, player, inventory, storage, template, boxCount, doBest);
                        }

                        var single = template.newStack(1);
                        var hasCount = storage.getCount(template);
                        var nonEquipment = inventory.getNonEquipmentItems();
                        var canStoreCount = ContainerHelper.canStoreCount(nonEquipment, single);

                        var requested = countGetter.get(ctx, inventory, template);

                        final int count;  // 在 doBest 条件判断中进行赋值
                        if (!doBest) {
                            if (hasCount < requested) {
                                var msg = Component.translatable(
                                        "feca.msg.cmd.infinityInventory.take.notEnough", hasCount, requested);
                                ctx.getSource().sendFailure(msg);
                                return CommandResult.FAILURE;
                            }

                            if (canStoreCount < requested) {
                                var msg = Component.translatable(
                                        "feca.msg.cmd.infinityInventory.take.noSpace", canStoreCount, requested);
                                ctx.getSource().sendFailure(msg);
                                return CommandResult.FAILURE;
                            }

                            if (!requireCountIsPositive(requested, ctx)) return CommandResult.FAILURE;
                            count = requested;
                        } else {
                            count = Math.min(requested, Math.min(hasCount, canStoreCount));

                            // 结果被截断为 0 时提示
                            if (count <= 0) {
                                var msg = hasCount <= 0
                                        ? Component.translatable(
                                            "feca.msg.cmd.infinityInventory.take.notEnough", hasCount, requested)
                                        : Component.translatable(
                                            "feca.msg.cmd.infinityInventory.take.noSpace", canStoreCount, requested);
                                ctx.getSource().sendFailure(msg);
                                return CommandResult.FAILURE;
                            }
                        }

                        var popCount = storage.tryPopTo(template, count, nonEquipment);

                        var name = single.getHoverName();
                        var msg = Component.translatable(
                                "feca.msg.cmd.infinityInventory.take.succ", popCount, name, storage.getCount(template));
                        ctx.getSource().sendSystemMessage(msg);

                        return CommandResult.SUCCESS;
                    });
                }

                private static int takeBoxed(
                        @NonNull CommandContext<CommandSourceStack> ctx,
                        @NonNull ServerPlayer player,
                        @NonNull Inventory inventory,
                        @NonNull InfinityInventoryStorage storage,
                        @NonNull ItemTemplate template,
                        int boxCount,
                        boolean doBest
                ) {
                    var source = ctx.getSource();
                    var single = template.newStack(1);
                    var name = single.getHoverName();
                    var nonEquipment = inventory.getNonEquipmentItems();

                    if (ContainerItemStackAccessor.isShulkerBox(single)) {
                        // 潜影盒不能再装进潜影盒：退化为「取一组」，与菜单右键取盒一致
                        var hasCount = storage.getCount(template);
                        if (hasCount <= 0) {
                            source.sendFailure(Component.translatable(
                                    "feca.msg.cmd.infinityInventory.take.notEnough", hasCount, 1));
                            return CommandResult.FAILURE;
                        }

                        var canStoreCount = ContainerHelper.canStoreCount(nonEquipment, single);
                        if (canStoreCount <= 0) {
                            source.sendFailure(Component.translatable(
                                    "feca.msg.cmd.infinityInventory.take.noSpace", canStoreCount, 1));
                            return CommandResult.FAILURE;
                        }

                        var popped = storage.tryPopTo(template, single.getMaxStackSize(), nonEquipment);
                        if (popped <= 0) {
                            source.sendFailure(Component.translatable(
                                    "feca.msg.cmd.infinityInventory.take.noSpace", canStoreCount,
                                    single.getMaxStackSize()));
                            return CommandResult.FAILURE;
                        }

                        source.sendSystemMessage(Component.translatable(
                                "feca.msg.cmd.infinityInventory.take.succ", popped, name, storage.getCount(template)));
                        return CommandResult.SUCCESS;
                    }

                    var hasCount = storage.getCount(template);
                    if (hasCount <= 0) {
                        source.sendFailure(Component.translatable(
                                "feca.msg.cmd.infinityInventory.take.notEnough", hasCount, 1));
                        return CommandResult.FAILURE;
                    }

                    final var perBox = single.getMaxStackSize() * ShulkerBoxBlockEntity.CONTAINER_SIZE;
                    final var boxesByItem = (int) (((long) hasCount + perBox - 1) / perBox);
                    final var boxesByShulker = storage.getCount(Items.SHULKER_BOX);
                    final var boxesBySpace = ContainerHelper.canStoreCount(nonEquipment, Items.SHULKER_BOX.getDefaultInstance());
                    final var maxBoxes = Math.min(boxesByItem, Math.min(boxesByShulker, boxesBySpace));

                    final int boxes;
                    if (!doBest) {
                        if (!requireCountIsPositive(boxCount, ctx)) return CommandResult.FAILURE;

                        if (boxCount > boxesByItem) {
                            source.sendFailure(Component.translatable(
                                    "feca.msg.cmd.infinityInventory.take.notEnough",
                                    hasCount, (long) boxCount * perBox));
                            return CommandResult.FAILURE;
                        }

                        if (boxCount > boxesByShulker) {
                            source.sendFailure(Component.translatable(
                                    "feca.msg.cmd.infinityInventory.take.box.noShulker", boxCount, boxesByShulker));
                            return CommandResult.FAILURE;
                        }

                        if (boxCount > boxesBySpace) {
                            source.sendFailure(Component.translatable(
                                    "feca.msg.cmd.infinityInventory.take.box.noSpace", boxesBySpace, boxCount));
                            return CommandResult.FAILURE;
                        }

                        boxes = boxCount;
                    } else {
                        if (maxBoxes <= 0) {
                            // 物品数量已在上面校验过非 0，此时只可能是缺空盒或背包放不下
                            var msg = boxesByShulker <= 0
                                    ? Component.translatable(
                                        "feca.msg.cmd.infinityInventory.take.box.noShulker", 1, boxesByShulker)
                                    : Component.translatable(
                                        "feca.msg.cmd.infinityInventory.take.box.noSpace", boxesBySpace, 1);
                            source.sendFailure(msg);
                            return CommandResult.FAILURE;
                        }

                        boxes = maxBoxes;
                    }

                    int takenBoxes = 0;
                    int takenItems = 0;
                    for (int i = 0; i < boxes; i++) {
                        // 已整体校验过，理论不会失败；失败时立即停手，已装好的盒子照常发放
                        if (!storage.pop(Items.SHULKER_BOX, 1)) break;

                        var shulker = Items.SHULKER_BOX.getDefaultInstance();
                        var box = ContainerItemStackAccessor.open(shulker);
                        var put = storage.tryPopTo(template, perBox, box.list());

                        // 未装入任何物品时不写 CONTAINER 组件：空的容器组件会让盒子变成带组件的变体条目
                        if (put > 0) box.save();

                        takenItems += put;
                        PlayerInventoryHelper.giveOrDrop(player, shulker);
                        takenBoxes++;
                    }

                    source.sendSystemMessage(Component.translatable(
                            "feca.msg.cmd.infinityInventory.take.box.succ",
                            takenBoxes, name, takenItems, storage.getCount(template)));
                    return CommandResult.SUCCESS;
                }
            }


            BooleanFunction<ArgumentBuilder<CommandSourceStack, ?>> createSubCommandTree = (boxed) -> {
                return Arguments.ITEM.require(buildContext)
                        .suggests(new SuggestionProviders.InventoryItemPriority(Arguments.ITEM.argumentType(buildContext)))
                        .then(Arguments.COUNT.require()
                                .executes(ExecutorCreator.create(CountGetter.FROM_ARGUMENT, false, boxed))
                        )
                        .then(Commands.literal("full")
                                .executes(ExecutorCreator.create((_, inventory, template) -> {
                                    return ContainerHelper.canStoreCount(
                                            inventory.getNonEquipmentItems(), template.newStack(1));
                                }, true, boxed))
                        );
            };

            return Commands.literal("take")
                    .then(Commands.literal("item")
                            .then(createSubCommandTree.apply(false))
                    )
                    .then(Commands.literal("box")
                            .then(createSubCommandTree.apply(true))
                    )
                    .then(createSubCommandTree.apply(false));
        }

        private static ArgumentBuilder<CommandSourceStack, ?> takeToPointingContainer(CommandBuildContext buildContext) {
            return Commands.literal("takeToPointingContainer")
                    .then(Arguments.ITEM.require(buildContext)
                            .suggests(new SuggestionProviders.InventoryItemPriority(Arguments.ITEM.argumentType(buildContext)))
                            .executes(PlayerExecutor.requireExecByPlayer((ctx, player) -> {
                                var source = ctx.getSource();
                                var template = templateOf(ctx);
                                var maxStackSize = template.newStack(1).getMaxStackSize();
                                var name = template.newStack(1).getHoverName();

                                var container = pointingContainer(player);
                                if (container == null) {
                                    source.sendFailure(Component.translatable(
                                            "feca.msg.cmd.infinityInventory.pointingContainer.none"));
                                    return CommandResult.FAILURE;
                                }

                                var storage = getStorage(player);
                                var available = storage.getCount(template);
                                if (available <= 0) {
                                    source.sendFailure(Component.translatable(
                                            "feca.msg.cmd.infinityInventory.takeToPointingContainer.notEnough", name));
                                    return CommandResult.FAILURE;
                                }

                                // 逐格写入，放不下的部分留在库存里（允许部分成功）
                                int placed = 0;

                                // 先合并进已有同类条目（物品 + 组件一致）且未满的槽位
                                for (int i = 0; i < container.getContainerSize() && placed < available; i++) {
                                    var slot = container.getItem(i);
                                    if (slot.isEmpty() || !template.equals(ItemTemplate.of(slot))) continue;

                                    var room = slot.getMaxStackSize() - slot.getCount();
                                    if (room <= 0) continue;

                                    var add = Math.min(room, available - placed);
                                    slot.setCount(slot.getCount() + add);
                                    container.setItem(i, slot);
                                    placed += add;
                                }

                                // 再填充空槽
                                for (int i = 0; i < container.getContainerSize() && placed < available; i++) {
                                    if (!container.getItem(i).isEmpty()) continue;

                                    var stack = template.newStack(Math.min(available - placed, maxStackSize));
                                    container.setItem(i, stack);
                                    placed += stack.getCount();
                                }

                                if (placed <= 0) {
                                    source.sendFailure(Component.translatable(
                                            "feca.msg.cmd.infinityInventory.takeToPointingContainer.noSpace", name));
                                    return CommandResult.FAILURE;
                                }

                                storage.tryPop(template, placed);
                                container.setChanged();

                                source.sendSystemMessage(Component.translatable(
                                        "feca.msg.cmd.infinityInventory.takeToPointingContainer.succ",
                                        placed, name, storage.getCount(template)));
                                return CommandResult.SUCCESS;
                            }))
                    );
        }

        private static ArgumentBuilder<CommandSourceStack, ?> count(CommandBuildContext buildContext) {
            return Commands.literal("count")
                    .then(Arguments.ITEM.require(buildContext)
                            .suggests(new SuggestionProviders.InventoryItemPriority(Arguments.ITEM.argumentType(buildContext)))
                            .executes(PlayerExecutor.requireExecByPlayer((ctx, player) -> {
                                var template = templateOf(ctx);
                                var storage = getStorage(player);

                                var count = storage.getCount(template);
                                var name = template.newStack(1).getHoverName();
                                // noinspection IfStatementWithIdenticalBranches
                                if (count <= 0) {
                                    var msg = Component.translatable(
                                            "feca.msg.cmd.infinityInventory.count.fail", name).withColor(TextColor.RED);
                                    ctx.getSource().sendSystemMessage(msg);
                                } else {
                                    var msg = Component.translatable(
                                            "feca.msg.cmd.infinityInventory.count.succ", count, name);

                                    var breakdown = countBreakdown(template.item(), count);
                                    if (breakdown != null) {
                                        msg.append(breakdown);
                                    }

                                    ctx.getSource().sendSystemMessage(msg);
                                }

                                // 参数是无组件物品时，提示还存在多少个带组件的变体（带组件条目只能按模板存取）
                                if (template.isPlain()) {
                                    int variants = storage.getVariantCount(template.item());
                                    if (variants > 0) {
                                        ctx.getSource().sendSystemMessage(Component.translatable(
                                                "feca.msg.cmd.infinityInventory.count.variantsHint",
                                                variants, name));
                                    }
                                }

                                return CommandResult.SUCCESS;
                            }))
                    );
        }
        /// 列出某物品在库存中的全部条目（无组件条目 + 带组件变体）
        private static ArgumentBuilder<CommandSourceStack, ?> variants(CommandBuildContext buildContext) {
            return Commands.literal("variants")
                    .then(Arguments.ITEM.require(buildContext)
                            .suggests(new SuggestionProviders.InventoryItemPriority(Arguments.ITEM.argumentType(buildContext)))
                            .executes(PlayerExecutor.requireExecByPlayer((ctx, player) -> {
                                // 只按物品过滤：输入里的组件不参与筛选
                                var item = templateOf(ctx).item();
                                var storage = getStorage(player);
                                var name = item.getDefaultInstance().getDisplayName();

                                List<ItemTemplate> templates = new ArrayList<>();
                                if (storage.getCount(ItemTemplate.of(item)) > 0) {
                                    templates.add(ItemTemplate.of(item));
                                }
                                templates.addAll(storage.getVariants(item));

                                if (templates.isEmpty()) {
                                    ctx.getSource().sendSystemMessage(Component.translatable(
                                            "feca.msg.cmd.infinityInventory.variants.empty", name));
                                    return CommandResult.SUCCESS;
                                }

                                ctx.getSource().sendSystemMessage(Component.translatable(
                                        "feca.msg.cmd.infinityInventory.variants.header", name, templates.size()));

                                int shown = Math.min(templates.size(), MAX_VARIANTS_SHOWN);
                                for (int i = 0; i < shown; i++) {
                                    var template = templates.get(i);
                                    var entryCount = storage.getCount(template);
                                    var msg = Component.literal("▪ ")
                                            .append(template.newStack().getDisplayName().copy().withStyle(ChatFormatting.AQUA))
                                            .append(" *" + entryCount);

                                    var breakdown = countBreakdown(item, entryCount);
                                    if (breakdown != null) {
                                        msg.append(breakdown);
                                    }
                                    ctx.getSource().sendSystemMessage(msg);
                                }
                                if (templates.size() > shown) {
                                    ctx.getSource().sendSystemMessage(Component.translatable(
                                            "feca.msg.cmd.infinityInventory.variants.more", templates.size() - shown));
                                }
                                ctx.getSource().sendSystemMessage(Component.translatable(
                                        "feca.msg.cmd.infinityInventory.variants.hint").withStyle(ChatFormatting.GRAY));

                                return CommandResult.SUCCESS;
                            }))
                    );
        }
        /// 一次最多展示的条目数，避免收藏了大量变体时刷屏
        private static final int MAX_VARIANTS_SHOWN = 20;

        private static ArgumentBuilder<CommandSourceStack, ?> sync() {
            // 申请完整快照
            final PlayerExecutor.IsPlayerExecutorEx syncFull = (ctx, player) -> {
                if (InfinityInventoryNetworking.requestFullSync(player)) {
                    ctx.getSource().sendSystemMessage(Component.translatable("feca.msg.cmd.infinityInventory.sync.full"));
                    return CommandResult.SUCCESS;
                }
                ctx.getSource().sendSystemMessage(Component.translatable("feca.msg.cmd.infinityInventory.sync.fail"));
                return CommandResult.FAILURE;
            };

            return Commands.literal("sync")
                    .requires(_ -> CommandInfinityInventorySync.isEnabled())
                    .executes(PlayerExecutor.requireExecByPlayer(syncFull))
                    .then(Commands.literal("full")
                            .executes(PlayerExecutor.requireExecByPlayer(syncFull))
                    )
                    .then(Commands.literal("partial")  // 申请自上次全量以来的补偿包
                            .executes(PlayerExecutor.requireExecByPlayer((ctx, player) -> {
                                if (InfinityInventoryNetworking.requestPartialSync(player)) {
                                    ctx.getSource().sendSystemMessage(Component.translatable("feca.msg.cmd.infinityInventory.sync.partial"));
                                    return CommandResult.SUCCESS;
                                }
                                ctx.getSource().sendSystemMessage(Component.translatable("feca.msg.cmd.infinityInventory.sync.fail"));
                                return CommandResult.FAILURE;
                            }))
                    );
        }
    }

    // ============================== UTILS ==============================
    /// 命令参数解析出的库存条目模板：物品 + 数据组件（数量恒为 1）
    ///
    /// 参数语法与 `/give` 一致，例如 `minecraft:diamond_sword[enchantments={levels:{"minecraft:sharpness":5}}]`；
    /// 不写组件时就是无组件条目，与旧用法完全兼容。
    private static @NonNull ItemTemplate templateOf(@NonNull CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        return ItemTemplate.of(Arguments.ITEM.itemStack(ctx));
    }

    /// @return 背包内与 {@code template} 的物品与组件完全一致的总数量
    private static int countInInventory(@NonNull Inventory inventory, @NonNull ItemTemplate template) {
        int count = 0;
        for (var stack : inventory) {
            if (stack.isEmpty()) continue;
            if (!template.equals(ItemTemplate.of(stack))) continue;
            count += stack.getCount();
        }
        return count;
    }

    /// 命令输出用的数量换算「x盒y组z个」
    ///
    /// @return 数量不足以凑出一组（换算后与原始数量等价）时返回 {@code null}，
    ///         调用方据此跳过该行，避免「1 个钻石」后面再跟一行「即 1个」
    private static @Nullable Component countBreakdown(@NonNull Item item, int count) {
        var text = ItemUtils.ConvertedStackInfo.of(item, count).toComponent();
        if (text.getString().isEmpty()) return null;

        return Component.literal(" (").withStyle(ChatFormatting.DARK_GRAY)
                .append(text.copy().withStyle(ChatFormatting.AQUA))
                .append(Component.literal(")").withStyle(ChatFormatting.DARK_GRAY));
    }

    // ============================== 指向的容器 ==============================

    /// 玩家视线指向的容器：方块容器（箱子/木桶/潜影盒等）或实体容器（箱子矿车/运输船）。
    ///
    /// 先按方块交互距离做方块射线检测：命中方块时只看该方块实体是不是容器
    /// （被非容器方块挡住时视为未指向）；只有完全没命中方块时，才沿同一视线找最近的实体容器。
    ///
    /// @return 未指向容器时返回 {@code null}
    private static @Nullable Container pointingContainer(@NonNull ServerPlayer player) {
        var level = player.level();

        var hit = player.pick(player.blockInteractionRange(), 0.0F, false);
        if (hit.getType() == HitResult.Type.BLOCK) {
            var pos = ((BlockHitResult) hit).getBlockPos();
            return level.isLoaded(pos) ? containerAt(level, pos) : null;
        }

        var eye = player.getEyePosition();
        var look = player.getViewVector(1.0F);
        var range = player.entityInteractionRange();
        var end = eye.add(look.scale(range));
        var searchBox = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0D);

        Container nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (var entity : level.getEntities(player, searchBox,
                candidate -> candidate instanceof Container && candidate.isAlive())) {
            var clip = entity.getBoundingBox().inflate(entity.getPickRadius()).clip(eye, end);
            if (clip.isEmpty()) continue;

            var distance = eye.distanceTo(clip.get());
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = (Container) entity;
            }
        }
        return nearest;
    }

    /// 指向位置上的方块容器。
    ///
    /// 大箱子（连接状态）是两个 27 格的方块实体，必须走 {@link ChestBlock#getContainer} 合并成
    /// {@code CompoundContainer} 才能看到全部 54 格；直接取方块实体只会拿到被指到的那一半。
    ///
    /// {@code ignoreBeingBlocked = true}：这是命令而不是开箱子界面，不做「上方有方块压住就开不了」的限制。
    static @Nullable Container containerAt(@NonNull Level level, @NonNull BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof Container container)) return null;

        var state = level.getBlockState(pos);
        if (state.getBlock() instanceof ChestBlock chestBlock) {
            var combined = ChestBlock.getContainer(chestBlock, state, level, pos, true);
            return combined != null ? combined : container;
        }
        return container;
    }

    private interface Arguments {
        class ItemArgument1 extends ItemArgument {
            public ItemArgument1(String name) {
                super(name);
            }
            @Override
            public ArgumentType<?> argumentType(CommandBuildContext ctx) {
                return super.argumentType(ctx);
            }
        }
        ItemArgument1 ITEM = new ItemArgument1("item-id");
        IntegerExpressionArgument COUNT = new IntegerExpressionArgument("item-count") {
            @Override
            public RequiredArgumentBuilder<CommandSourceStack, ?> require() {
                return super.require().suggests((_, builder) -> {
                    return SharedSuggestionProvider.suggest(new String[]{
                        "64", "1728"
                    }, builder);
                });
            }
        };
    }

    private static class SuggestionProviders {
        private static class InventoryItemOnly implements SuggestionProvider<CommandSourceStack> {
            @Override
            public CompletableFuture<Suggestions> getSuggestions(
                    @NonNull CommandContext<CommandSourceStack> context,
                    SuggestionsBuilder builder
            ) throws CommandSyntaxException {
                if (!context.getSource().isPlayer()) {
                    return builder.buildFuture();
                }
                var player = context.getSource().getPlayer();
                if (player == null) {
                    return builder.buildFuture();
                }

                // 主手物品已经在 inventory 存在，但在前面提前注册，可以优化交互体验
                suggestIfNonEmpty(builder, player.getItemInHand(InteractionHand.MAIN_HAND));
                // 副手不存在于 inventory，需要额外添加
                suggestIfNonEmpty(builder, player.getItemInHand(InteractionHand.OFF_HAND));

                for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
                    suggestIfNonEmpty(builder, stack);
                }

                return builder.buildFuture();
            }

            private static void suggestIfNonEmpty(SuggestionsBuilder builder, @NonNull ItemStack stack) {
                if (!stack.isEmpty()) builder.suggest(stack.getItem().toString());
            }
        }
        private static class InventoryItemPriority extends InventoryItemOnly {
            private final ArgumentType<?> argumentType;

            private InventoryItemPriority(ArgumentType<?> argumentType) {
                this.argumentType = argumentType;
            }

            @Override
            public @NonNull CompletableFuture<Suggestions> getSuggestions(
                    @NonNull CommandContext<CommandSourceStack> context,
                    @NonNull SuggestionsBuilder builder
            ) throws CommandSyntaxException {
                SuggestionsBuilder selfBuilder = new SuggestionsBuilder(builder.getInput(), builder.getStart());
                CompletableFuture<Suggestions> selfFuture = super.getSuggestions(context, selfBuilder);

                SuggestionsBuilder originalBuilder = new SuggestionsBuilder(builder.getInput(), builder.getStart());
                CompletableFuture<Suggestions> originalFuture = argumentType.listSuggestions(context, originalBuilder);

                return selfFuture.thenCombine(originalFuture, (selfSuggestions, originalSuggestions) -> {
                    Set<String> seen = new HashSet<>();
                    List<Suggestion> combined = new ArrayList<>();

                    for (Suggestion s : selfSuggestions.getList()) {
                        if (seen.add(s.getText())) {
                            combined.add(s);
                        }
                    }
                    for (Suggestion s : originalSuggestions.getList()) {
                        if (seen.add(s.getText())) {
                            combined.add(s);
                        }
                    }

                    return new Suggestions(
                            StringRange.between(builder.getStart(), builder.getInput().length()),
                            combined
                    );
                });
            }
        }
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private static boolean requireCountIsPositive(int count, CommandContext<CommandSourceStack> ctx) {
        if (count <= 0) {
            ctx.getSource().sendFailure(Component.translatable(
                    "feca.msg.cmd.infinityInventory.err.countNotPositive", count));
            return false;
        }
        return true;
    }


    private interface CountGetter {
        int get(CommandContext<CommandSourceStack> ctx, Inventory inventory, ItemTemplate template) throws CommandSyntaxException;

        CountGetter FROM_ARGUMENT = (ctx, _, _) -> Arguments.COUNT.calcAsInt(ctx);
    }





    // ============================== DEBUG ==============================
    private static void registerDebug() {
        interface CountGetter {
            int get(CommandContext<CommandSourceStack> ctx, InfinityInventoryStorage storage, ItemTemplate template) throws CommandSyntaxException;

            CountGetter FROM_ARGUMENT = (ctx, _, _) -> Arguments.COUNT.calcAsInt(ctx);
        }

        final Function<CountGetter, Command<CommandSourceStack>> storeExecCreator = countGetter -> {
            return PlayerExecutor.requireExecByPlayer((ctx, player) -> {
                var template = templateOf(ctx);
                var storage = getStorage(player);
                var count = countGetter.get(ctx, storage, template);
                if (!requireCountIsPositive(count, ctx)) return CommandResult.FAILURE;

                storage.modifyCount(template, count);
                var msg = Component.translatable(
                        "feca.msg.cmd.infinityInventory.debug.store.succ", count, storage.getCount(template));
                ctx.getSource().sendSystemMessage(msg);

                return CommandResult.SUCCESS;
            });
        };
        final Function<CountGetter, Command<CommandSourceStack>> takeExecCreator = countGetter -> {
            return PlayerExecutor.requireExecByPlayer((ctx, player) -> {
                var template = templateOf(ctx);
                var storage = getStorage(player);
                var count = countGetter.get(ctx, storage, template);
                if (!requireCountIsPositive(count, ctx)) return CommandResult.FAILURE;

                storage.modifyCount(template, -count);
                var msg = Component.translatable(
                        "feca.msg.cmd.infinityInventory.debug.take.succ", count, storage.getCount(template));
                ctx.getSource().sendSystemMessage(msg);
                return CommandResult.SUCCESS;
            });
        };

        final BiFunction<CommandBuildContext, Command<CommandSourceStack>, RequiredArgumentBuilder<CommandSourceStack, ?>> requireArgsAndExec = (bc, exe) -> {
            return Arguments.ITEM.require(bc)
                    .suggests(new SuggestionProviders.InventoryItemPriority(Arguments.ITEM.argumentType(bc)))
                    .then(Arguments.COUNT.require()
                            .executes(exe)
                    );
        };

        FeCADebug.registerSubCommand("infinityInventory", (builder, buildContext, _) -> builder
                .then(Commands.literal("doWithInfinity")
                        .then(Commands.literal("store")
                                .then(requireArgsAndExec.apply(buildContext, storeExecCreator.apply(CountGetter.FROM_ARGUMENT)))
                        )
                        .then(Commands.literal("storeToCount")
                                .then(requireArgsAndExec.apply(buildContext, storeExecCreator.apply((ctx, storage, template) -> {
                                    return Arguments.COUNT.calcAsInt(ctx) - storage.getCount(template);
                                })))
                        )
                        .then(Commands.literal("take")
                                .then(requireArgsAndExec.apply(buildContext, takeExecCreator.apply(CountGetter.FROM_ARGUMENT)))
                        )
                        .then(Commands.literal("takeToCount")
                                .then(requireArgsAndExec.apply(buildContext, takeExecCreator.apply((ctx, storage, template) -> {
                                    return storage.getCount(template) - Arguments.COUNT.calcAsInt(ctx);
                                })))
                        )
                )
                .then(Commands.literal("clear")
                        .executes(PlayerExecutor.requireExecByPlayer((ctx, player) -> {
                            getStorage(player).clear();
                            ctx.getSource().sendSystemMessage(Component.translatable(
                                    "feca.msg.cmd.infinityInventory.debug.clear.succ"));
                            return CommandResult.SUCCESS;
                        }))
                )
        );
    }
}
