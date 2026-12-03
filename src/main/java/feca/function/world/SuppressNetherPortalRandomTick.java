package feca.function.world;

import feca.rule.Rules;
import feca.rule.option.SuppressNetherPortalRandomTickOptions;
import feca.rule.util.RuleImpl;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public class SuppressNetherPortalRandomTick implements RuleImpl {
    public static SuppressNetherPortalRandomTickOptions getOption() {
        return Rules.World.suppressNetherPortalRandomTick;
    }

    public static boolean isEnabled() {
        return getOption() != SuppressNetherPortalRandomTickOptions.FALSE;
    }


    public static boolean shouldSuppress(ResourceKey<Level> dimension, BlockPos pos) {
        return switch (getOption()) {
            case FALSE -> false;
            case TRUE -> true;
            case BELOW_128 -> pos.getY() < 128;
            case BELOW_0 -> pos.getY() < 0;
            case NOT_NETHER -> Level.NETHER != dimension;
            case NOT_NETHER_AND_BELOW_128 -> Level.NETHER != dimension && pos.getY() < 128;
            case NOT_NETHER_AND_BELOW_0 -> Level.NETHER != dimension && pos.getY() < 0;
        };
    }
}
