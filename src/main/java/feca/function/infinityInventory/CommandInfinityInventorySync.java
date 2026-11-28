package feca.function.infinityInventory;

import feca.rule.Rules;
import feca.rule.util.RuleImpl;

public class CommandInfinityInventorySync implements RuleImpl {
    public static boolean isEnabled() {
        return Rules.InfinityInventory.commandInfinityInventorySync;
    }
}
