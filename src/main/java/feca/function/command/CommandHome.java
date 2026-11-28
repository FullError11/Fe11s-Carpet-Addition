package feca.function.command;

import feca.command.Home;
import feca.rule.Rules;
import feca.rule.option.CommandPermissionOptions;
import feca.rule.util.RuleImpl;
import feca.util.ClassForceLoader;

public class CommandHome implements RuleImpl {
    public static CommandPermissionOptions getOption() {
        return Rules.Command.commandHome;
    }

    static {
        ClassForceLoader.load(Home.class);
    }
}
