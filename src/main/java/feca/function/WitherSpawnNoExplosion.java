package feca.function;

import feca.rule.Rules;
import feca.rule.util.RuleImpl;

public class WitherSpawnNoExplosion implements RuleImpl {
    public static boolean isEnabled() {
        return Rules.witherSpawnNoExplosion;
    }
}
