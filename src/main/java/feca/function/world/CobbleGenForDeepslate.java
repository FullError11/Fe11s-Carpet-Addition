package feca.function.world;

import feca.function.common.CobbleGenCustomBlock;
import feca.rule.Rules;
import feca.rule.util.RuleImpl;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

public class CobbleGenForDeepslate implements RuleImpl {
    public static boolean isEnabled() { return Rules.World.cobbleGenForDeepslate; }

    static {
        CobbleGenCustomBlock.register(
                Level.OVERWORLD,
                new CobbleGenCustomBlock.CustomBlockData(
                        pos -> isEnabled() && pos.getY() < 0 ,
                        Blocks.COBBLED_DEEPSLATE,
                        Blocks.DEEPSLATE
                )
        );
    }
}
