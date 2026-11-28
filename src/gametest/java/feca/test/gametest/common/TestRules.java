package feca.test.gametest.common;

import feca.rule.Rules;
import feca.rule.option.CollectibleSpawnEggOptions;
import feca.rule.option.CommandPermissionOptions;
import org.jspecify.annotations.NonNull;

import java.util.function.BooleanSupplier;

/// GameTest 用到的规则开关：每项都是 `Rules.<分组>.<规则>` 的读写函数对。
///
/// <p>集中在这里，一是让「本测试改了哪条规则」一眼可见，二是规则字段被改名或挪走时
/// 编译期就报错，而不是运行期静默失效。</p>
public final class TestRules {
    private TestRules() {}

    /* ==================== 布尔规则 ==================== */

    public static final RuleSwap.BooleanRule LARGE_BUCKET =
            bool(() -> Rules.Fn.largeBucket, v -> Rules.Fn.largeBucket = v);

    public static final RuleSwap.BooleanRule FORCE_TURTLE_EGG_HATCHING =
            bool(() -> Rules.Block.forceTurtleEggHatching, v -> Rules.Block.forceTurtleEggHatching = v);

    public static final RuleSwap.BooleanRule RIPENABLE_SUGARCANE =
            bool(() -> Rules.Block.ripenableSugarcane, v -> Rules.Block.ripenableSugarcane = v);

    public static final RuleSwap.BooleanRule RIPENABLE_CACTUS =
            bool(() -> Rules.Block.ripenableCactus, v -> Rules.Block.ripenableCactus = v);

    public static final RuleSwap.BooleanRule COMMAND_INFINITY_INVENTORY_STORE_PICKED = bool(
            () -> Rules.InfinityInventory.commandInfinityInventoryStorePicked,
            v -> Rules.InfinityInventory.commandInfinityInventoryStorePicked = v);

    /* ==================== 枚举规则 ==================== */

    public static RuleSwap.@NonNull Restore collectibleSpawnEgg(@NonNull CollectibleSpawnEggOptions value) {
        return RuleSwap.of(() -> Rules.Fn.collectibleSpawnEgg, v -> Rules.Fn.collectibleSpawnEgg = v, value);
    }

    public static RuleSwap.@NonNull Restore commandObserverFreezeAreas(@NonNull CommandPermissionOptions value) {
        return RuleSwap.of(
                () -> Rules.Command.commandObserverFreezeAreas,
                v -> Rules.Command.commandObserverFreezeAreas = v,
                value);
    }

    public static RuleSwap.@NonNull Restore infinityInventory(@NonNull CommandPermissionOptions value) {
        return RuleSwap.of(
                () -> Rules.InfinityInventory.infinityInventory,
                v -> Rules.InfinityInventory.infinityInventory = v,
                value);
    }

    private static RuleSwap.@NonNull BooleanRule bool(
            @NonNull BooleanSupplier getter, RuleSwap.@NonNull BooleanSetter setter) {
        return new RuleSwap.BooleanRule(getter, setter);
    }
}
