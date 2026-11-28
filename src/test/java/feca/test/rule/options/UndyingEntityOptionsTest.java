package feca.test.rule.options;

import feca.rule.option.UndyingEntityOptions;
import feca.test.support.GameBootstrap;
import net.minecraft.core.Holder;
import net.minecraft.world.damagesource.DamageType;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 组件测试: {@link UndyingEntityOptions} 的伤害白名单语义。
 *
 * <p>这是规则 {@code undyingFakePlayer} / {@code undyingSnowGolem} 唯一的配置语义，
 * 因此按「白名单内 / 白名单外」验证，而不是复述枚举常量表。</p>
 */
class UndyingEntityOptionsTest {
    @BeforeAll
    static void bootstrap() {
        // DamageType / DamageEffects 的静态初始化需要内置注册表
        GameBootstrap.ensure();
    }

    /// 不受任何白名单保护的伤害类型（{@code Holder.direct} 没有注册表键，因此永远不匹配白名单）
    @Contract(" -> new")
    private static @NonNull Holder<DamageType> unmatchedDamage() {
        return Holder.direct(new DamageType("feca_test", 0.0f));
    }

    @Test
    @DisplayName("FALSE：任何伤害都不忽略")
    void falseNeverMissesDamage() {
        assertFalse(UndyingEntityOptions.FALSE.shouldMissDamage(unmatchedDamage()));
    }

    @Test
    @DisplayName("ONLY_VOID / PLAYER：白名单之外的伤害一律忽略")
    void nonWhitelistedDamageIsMissed() {
        assertTrue(UndyingEntityOptions.ONLY_VOID.shouldMissDamage(unmatchedDamage()));
        assertTrue(UndyingEntityOptions.PLAYER.shouldMissDamage(unmatchedDamage()));
    }
}
