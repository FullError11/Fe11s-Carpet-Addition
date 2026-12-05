package feca.function.world;

import feca.function.common.CobbleGenCustomBlock;
import feca.rule.Rules;
import feca.rule.util.RuleImpl;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

public class CobbleGenForEndStone implements RuleImpl {
    public static boolean isEnabled() { return Rules.World.cobbleGenForEndStone; }

    static {
        CobbleGenCustomBlock.register(
                Level.END,
                CobbleGenCustomBlock.CustomBlockData.same(_ -> isEnabled(), Blocks.END_STONE)
        );
    }
}
