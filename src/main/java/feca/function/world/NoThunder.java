package feca.function.world;

import feca.rule.Rules;
import feca.rule.util.RuleImpl;

public class NoThunder implements RuleImpl {
    public static boolean isEnabled() {
        return Rules.World.noThunder;
    }
}
