package feca.function.block;

import feca.rule.Rules;
import feca.rule.util.RuleImpl;

public class CopyableSapling implements RuleImpl {
    public static boolean isEnabled() { return Rules.Block.copyableSapling; }
}
