package feca.function.block;

import feca.registry.MineableBlockRegistry;
import feca.rule.Rules;
import feca.rule.option.MineableBlockOptions;
import feca.rule.util.RuleImpl;
import net.minecraft.world.level.block.Blocks;

public class MineableBuddingAmethyst implements RuleImpl {
    public static MineableBlockOptions getOption() {
        return Rules.Block.mineableBuddingAmethyst;
    }

    public static boolean isEnabled() { return getOption() != MineableBlockOptions.FALSE; }

    static {
        MineableBlockRegistry.register(Blocks.BUDDING_AMETHYST, MineableBuddingAmethyst::getOption);
    }
}
