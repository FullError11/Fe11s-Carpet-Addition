package feca.function.block;

import feca.rule.Rules;
import feca.rule.util.RuleImpl;

public class ImpactResistantPot implements RuleImpl {
    public static boolean isEnabled() {
        return Rules.Block.impactResistantPot;
    }
}
