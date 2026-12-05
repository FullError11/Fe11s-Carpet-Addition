package feca.function.common;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.NonNull;

import java.util.*;
import java.util.function.Predicate;

public class CobbleGenCustomBlock {
    // dimension -> A[]
    //     A: predicate -> B
    //     B: default, down
    private static final Map<ResourceKey<Level>, List<CustomBlockData>> CUSTOM_BLOCK_MAP = new HashMap<>();

    /// @param predicate 谓词，BlockPos 为生成点坐标
    /// @param defaultBlock 默认情况下(水流向岩浆时)生成的方块 *(原版为 '圆石')*
    /// @param downBlock 岩浆向下流向水时生成的方块 *(原版为 '石头')*
    @SuppressWarnings("unused")
    public record CustomBlockData(Predicate<BlockPos> predicate, Block defaultBlock, Block downBlock) {
        /// 生成相同方块
        /// @see CustomBlockData
        public static @NonNull CustomBlockData same(Predicate<BlockPos> predicate, Block block) {
            return new CustomBlockData(predicate, block, block);
        }

        /// 谓词总是返回 true
        /// @see CustomBlockData
        @Contract("_, _ -> new")
        public static @NonNull CustomBlockData always(Block defaultBlock, Block downBlock) {
            return new CustomBlockData(_ -> true, defaultBlock, downBlock);
        }

        /// 谓词总是返回 true 且只生成一种方块
        /// @see CustomBlockData#same
        /// @see CustomBlockData#always
        @Contract("_ -> new")
        public static @NonNull CustomBlockData alwaysAndSame(Block block) {
            return new CustomBlockData(_ -> true, block, block);
        }

    }

    /// @apiNote 先注册的会阻断后注册的
    public static void register(ResourceKey<Level> dimension, CustomBlockData customBlockData) {
        CUSTOM_BLOCK_MAP.computeIfAbsent(dimension, _ -> new ArrayList<>()).add(customBlockData);
    }

    /// @apiNote 返回值只读
    public static @NonNull Iterable<CustomBlockData> get(ResourceKey<Level> dimension) {
        return CUSTOM_BLOCK_MAP.getOrDefault(dimension, List.of());
    }
}
