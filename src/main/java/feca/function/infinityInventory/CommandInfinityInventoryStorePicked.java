package feca.function.infinityInventory;

import feca.rule.Rules;
import feca.rule.util.RuleImpl;
import feca.util.ContainerItemStackAccessor;
import feca.util.mixin.PickUpToStorageHolder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.NonNull;

public class CommandInfinityInventoryStorePicked implements RuleImpl {
    public static boolean isEnabled() {
        return Rules.InfinityInventory.commandInfinityInventoryStorePicked;
    }

    // ============================== 拾取进入无限库存 ==============================

    /// 玩家的 拾取进入无限库存 开关。
    public static @NonNull PickUpToStorageHolder pickUpToStorage(@NonNull ServerPlayer player) {
        return ((PickUpToStorageHolder.Getter) player).feca$getPickUpToStorage();
    }

    /// 该玩家的掉落物是否应当直接进入无限库存。
    public static boolean isPickUpToStorageEnabled(@NonNull ServerPlayer player) {
        return isEnabled() && InfinityInventory.isEnabled() && pickUpToStorage(player).isEnabled();
    }

    /// @return 完全成功（{@code stackRef} 已清空）；部分或完全失败返回 {@code false}
    @SuppressWarnings("UnusedReturnValue")
    public static boolean tryPickUpToStorage(ServerPlayer player, ItemEntity entity, @NonNull ItemStack stackRef) {
        if (!isPickUpToStorageEnabled(player)) return false;

        switch (ContainerItemStackAccessor.getStatus(stackRef)) {
            // 仅允许 空的，纯净的，纯净且满的 容器
            case EMPTY, PURE, FULL_AND_PURE: break;
            default: return false;
        }

        final var storage = InfinityInventory.getStorage(player);
        final var item = stackRef.getItem();

        int before = stackRef.getCount();
        storage.push(stackRef);
        int moved = before - stackRef.getCount();
        if (moved <= 0) return false;

        player.take(entity, moved);
        player.awardStat(Stats.ITEM_PICKED_UP.get(item), moved);

        return moved == before;
    }

}
