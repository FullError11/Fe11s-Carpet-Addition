package feca.function.command;

import feca.command.VillagerTradableItem;
import feca.rule.Rules;
import feca.rule.option.CommandPermissionOptions;
import feca.rule.util.RuleImpl;
import feca.util.ClassForceLoader;

public class CommandVillagerTradableItem implements RuleImpl {
    public static CommandPermissionOptions getOption() {
        return Rules.Command.commandVillagerTradableItem;
    }

    static {
        ClassForceLoader.load(VillagerTradableItem.class);
    }
}
