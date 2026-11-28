package feca.test.component.utils;

import feca.util.ColorCollectionUtils;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.ColorCollection;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 组件测试: {@link ColorCollectionUtils} 中 FeCA 自己的那部分逻辑。
 *
 * <p>{@code iterable} / {@code toList} / {@code map} / {@code pick} / {@code zipMap}
 * 都只是转手调用原版 {@link ColorCollection}，其责任不在本模组，这里不再重复测试。</p>
 */
class ColorCollectionUtilsTest {
    /// 用序号字符串构造一个可区分顺序的 16 色集合
    private static ColorCollection<String> numbered() {
        final List<String> values = new java.util.ArrayList<>();
        for (int i = 0; i < 16; i++) {
            values.add("c" + i);
        }
        return ColorCollectionUtils.fromList(values);
    }

    @Test
    @DisplayName("fromList 按 16 色顺序原位组装（顺序错位会让羊毛统计串色）")
    void fromListKeepsOrder() {
        final ColorCollection<String> colors = numbered();

        assertEquals("c0", colors.white());
        assertEquals("c15", colors.black());
        assertEquals("c3", colors.lightBlue());
    }

    @Test
    @DisplayName("fromList 元素数不为 16 时抛 IllegalArgumentException")
    void fromListRejectsWrongSize() {
        assertThrows(IllegalArgumentException.class,
                () -> ColorCollectionUtils.fromList(List.of("a", "b")));
        assertThrows(IllegalArgumentException.class,
                () -> ColorCollectionUtils.fromList(List.of()));
    }

    @Test
    @DisplayName("colorAt 按色号取色，越界抛 IndexOutOfBoundsException")
    void colorAtIndexing() {
        assertEquals(DyeColor.WHITE, ColorCollectionUtils.colorAt(0));
        assertEquals(DyeColor.BLACK, ColorCollectionUtils.colorAt(15));

        assertThrows(IndexOutOfBoundsException.class, () -> ColorCollectionUtils.colorAt(-1));
        assertThrows(IndexOutOfBoundsException.class, () -> ColorCollectionUtils.colorAt(16));
    }
}
