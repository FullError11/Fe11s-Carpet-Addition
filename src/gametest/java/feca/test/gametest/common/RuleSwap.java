package feca.test.gametest.common;

import org.jspecify.annotations.NonNull;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/// 临时改写规则字段，测试结束后还原。
///
/// <p>规则字段一律直接用 `Rules.<分组>.<规则>` 引用，不按规则名反射：
/// 字段改名或被移动时编译器会直接报错，而不是运行期才静默找不到。</p>
///
/// <p>{@code gametest} 源集与 JUnit 的 {@code test} 源集不共享类路径，
/// L1 侧对应的工具见 {@code feca.test.support.RuleSwap}。</p>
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

    /// 一组可读写的布尔规则字段，供需要在多个用例间复用的工具类持有
    public record BooleanRule(@NonNull BooleanSupplier getter, @NonNull BooleanSetter setter) {
        /// @return 还原句柄，配合 try-with-resources 使用
        public @NonNull Restore apply(boolean value) {
            return ofBoolean(getter, setter, value);
        }
    }

    private RuleSwap() {}

    /// 改写任意类型的规则字段
    ///
    /// @param getter 读取规则字段，如 {@code () -> Rules.Recipe.reverseWoolCrafting}
    /// @param setter 写入规则字段，如 {@code v -> Rules.Recipe.reverseWoolCrafting = v}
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
