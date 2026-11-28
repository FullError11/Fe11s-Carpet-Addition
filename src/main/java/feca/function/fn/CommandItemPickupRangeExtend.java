package feca.function.fn;

import feca.rule.Rules;
import feca.rule.option.CommandPermissionOptions;
import feca.rule.util.RuleImpl;

public class CommandItemPickupRangeExtend implements RuleImpl {
    public static CommandPermissionOptions getOption() {
        return CommandPermissionOptions.FALSE;
    }

    public static boolean isEnabled() {
        return Rules.Fn.commandItemPickupRangeExtend != CommandPermissionOptions.FALSE;
    }
}
