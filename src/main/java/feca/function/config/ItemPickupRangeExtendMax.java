package feca.function.config;

import feca.command.ItemPickupRangeExtend;
import feca.rule.Rules;
import feca.rule.util.RuleImpl;
import feca.rule.validator.PickupRangeExtendMaxValidator;
import feca.util.ClassForceLoader;

public class ItemPickupRangeExtendMax implements RuleImpl {
    static {
        ClassForceLoader.load(ItemPickupRangeExtend.class);
    }

    public static final float LIMIT_MAX = PickupRangeExtendMaxValidator.LIMIT_MAX;

    public static float getValue() {
        return Rules.Config.itemPickupRangeExtendMax;
    }

    /// @return 当前允许的最大额外水平拾取距离
    public static float limit() {
        return Math.clamp(getValue(), 0.0F, LIMIT_MAX);
    }
}
