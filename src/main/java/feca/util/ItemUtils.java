package feca.util;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.List;

@SuppressWarnings("unused")
public class ItemUtils {
    public record ConvertedStackInfo(int boxes, int stacks, int items) {
        public static final ConvertedStackInfo EMPTY = new ConvertedStackInfo(0, 0, 0);

        private static @NonNull ConvertedStackInfo cantStacked(Item item, int count) {
            boolean canBeBoxed = !(Block.byItem(item) instanceof ShulkerBoxBlock);
            int perBox = ShulkerBoxBlockEntity.CONTAINER_SIZE;

            int boxes = canBeBoxed ? count / perBox : 0;
            int remainder = canBeBoxed ? count % perBox : count;

            return new ConvertedStackInfo(boxes, 0, remainder);
        }

        /// 将物品转换为 x盒y组z个
        public static ConvertedStackInfo of(Item item, int count) {
            if (count <= 0) return EMPTY;

            int maxStack = item.getDefaultMaxStackSize();
            if (maxStack <= 0) return cantStacked(item, count);

            boolean canBeBoxed = !(Block.byItem(item) instanceof ShulkerBoxBlock);
            int perBox = maxStack * ShulkerBoxBlockEntity.CONTAINER_SIZE;

            int boxes = 0;
            int remainder = count;

            if (canBeBoxed && perBox > 0) {
                boxes = count / perBox;
                remainder = count % perBox;
            }

            int stacks = 0;
            int items = remainder;

            if (maxStack > 1) {
                stacks = remainder / maxStack;
                items = remainder % maxStack;
            }

            return new ConvertedStackInfo(boxes, stacks, items);
        }

        /// 组合为 x盒y组z个 的可翻译文本
        ///
        /// @return 没有盒也没有组时返回 {@link Component#empty()}：
        /// 此时换算结果与原始数量等价，再显示一遍只是噪音
        public @NonNull Component toComponent() {
            if (boxes <= 0 && stacks <= 0) return Component.empty();

            List<Component> parts = new ArrayList<>(3);
            if (boxes > 0) parts.add(Component.translatable("feca.msg.common.count.box", boxes));
            if (stacks > 0) parts.add(Component.translatable("feca.msg.common.count.stack", stacks));
            if (items > 0) parts.add(Component.translatable("feca.msg.common.count.item", items));

            MutableComponent text = Component.empty();
            for (int i = 0; i < parts.size(); i++) {
                if (i > 0) text.append(" ");
                text.append(parts.get(i));
            }
            return text;
        }
    }
}
