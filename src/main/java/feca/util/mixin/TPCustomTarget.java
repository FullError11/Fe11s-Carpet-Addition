package feca.util.mixin;

import feca.function.command.CommandEndPortalTPRedirect;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/// 末地传送门方块实体上的目标点缓存。
///
/// 区域表的版本号不变时直接命中缓存；版本号变化（增删改区域）才重新查询，
/// 因此传送门每次触发都不会遍历区域表。
public class TPCustomTarget {
    public interface Getter {
        TPCustomTarget feca$getTPCustomTarget();
    }

    // 与 FreezeStats 同样从 MAX_VALUE 起步，保证第一次查询一定触发一次计算
    private int version = Integer.MAX_VALUE;
    private @Nullable BlockPos target;

    public @Nullable BlockPos targetAt(@NonNull ResourceKey<Level> dimension, @NonNull BlockPos pos) {
        var entry = CommandEndPortalTPRedirect.DIMENSION_MAP.getEntryNullable(dimension);
        if (entry == null) {
            version = Integer.MAX_VALUE;
            target = null;
            return null;
        }

        final int cloudVersion = entry.version();
        if (version != cloudVersion) {
            version = cloudVersion;
            target = CommandEndPortalTPRedirect.findTarget(dimension, pos);
        }
        return target;
    }
}
