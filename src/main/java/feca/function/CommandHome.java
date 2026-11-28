package feca.function;

import feca.command.Home;
import feca.rule.util.RuleImpl;
import feca.util.ClassForceLoader;

public class CommandHome implements RuleImpl {
    static {
        ClassForceLoader.load(Home.class);
    }
}
