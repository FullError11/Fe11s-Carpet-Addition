package feca.test.support;

import org.jspecify.annotations.NonNull;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/// 临时改写规则字段，用完还原。
///
/// <p>规则字段一律直接写 {@code Rules.<分组>.<规则>}，不按规则名反射：
/// 字段被改名或挪动分组时编译期就会报错，而不是运行期静默跳过。</p>
///
/// <p>{@code test} 源集与 GameTest 源集不共享类路径，
/// L2 侧对应的工具见 {@code feca.test.gametest.common.RuleSwap}。</p>
@SuppressWarnings("unused")
public final class RuleSwap {
    /// 还原句柄：close 不抛受检异常，便于 try-with-resources
    @FunctionalInterface
    public interface Restore extends AutoCloseable {
        @Override
        void close();
    }

    /// 布尔规则字段的写入口
    @FunctionalInterface
    public interface BooleanSetter {
        void set(boolean value);
    }

    private RuleSwap() {}

    /// 改写任意类型的规则字段
    ///
    /// @param getter 读取规则字段，如 {@code () -> Rules.Block.hardTurtleEgg}
    /// @param setter 写入规则字段，如 {@code v -> Rules.Block.hardTurtleEgg = v}
    /// @return 还原句柄，配合 try-with-resources 使用
    public static <T> @NonNull Restore of(
            @NonNull Supplier<T> getter, @NonNull Consumer<T> setter, T value) {
        final T previous = getter.get();
        setter.accept(value);
        return () -> setter.accept(previous);
    }

    /// 改写布尔规则字段（避免在调用处装箱）
    ///
    /// @return 还原句柄，配合 try-with-resources 使用
    public static @NonNull Restore ofBoolean(
            @NonNull BooleanSupplier getter, @NonNull BooleanSetter setter, boolean value) {
        final boolean previous = getter.getAsBoolean();
        setter.set(value);
        return () -> setter.set(previous);
    }
}
