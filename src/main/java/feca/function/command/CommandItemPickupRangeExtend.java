package feca.function.command;

import feca.function.config.ItemPickupRangeExtendMax;
import feca.rule.Rules;
import feca.rule.option.CommandPermissionOptions;
import feca.rule.util.RuleImpl;
import feca.util.mixin.PickupRangeHolder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.NonNull;

public class CommandItemPickupRangeExtend implements RuleImpl {
    public static CommandPermissionOptions getOption() {
        return Rules.Command.commandItemPickupRangeExtend;
    }

    public static boolean isEnabled() {
        return getOption() != CommandPermissionOptions.FALSE;
    }


    /// 玩家的 拾取范围拓展 设置
    public static @NonNull PickupRangeHolder range(@NonNull ServerPlayer player) {
        return ((PickupRangeHolder.Getter) player).feca$getPickupRange();
    }

    /// @return 该玩家实际的额外水平拾取距离
    public static float extraRangeOf(@NonNull ServerPlayer player) {
        return Math.min(range(player).getExtraRange(), ItemPickupRangeExtendMax.limit());
    }

    /// 扩大拾取查询盒：只加水平方向(xz面)
    public static @NonNull AABB expandForPlayer(@NonNull Player player, @NonNull AABB searchBox) {
        if (!(player instanceof ServerPlayer serverPlayer)) return searchBox;

        final float extra = extraRangeOf(serverPlayer);
        if (extra <= 0.0F) return searchBox;

        return searchBox.inflate(extra, 0.0, extra);
    }
}
