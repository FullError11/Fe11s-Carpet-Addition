package feca.function;

import feca.command.VillagerTradableItem;
import feca.rule.util.RuleImpl;
import feca.util.ClassForceLoader;

public class CommandVillagerTradableItem implements RuleImpl {
    static {
        ClassForceLoader.load(VillagerTradableItem.class);
    }
}
