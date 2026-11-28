package feca.function;

import feca.rule.Rules;
import feca.rule.option.CommandPermissionOptions;
import feca.rule.util.RuleImpl;

public class CommandItemPickupRangeExtend implements RuleImpl {
    public static boolean isEnabled() {
        return Rules.commandItemPickupRangeExtend != CommandPermissionOptions.FALSE;
    }
}
