package feca.registry;

import feca.rule.option.MineableBlockOptions;
import net.minecraft.world.level.block.Block;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public class MineableBlockRegistry {
    // TODO: 考虑直接把 supplier mixin 到 Block 里，减少一次查表开销
    private static final Map<Block, Supplier<MineableBlockOptions>> RULE_MAP = new HashMap<>();

    public static void register(Block block, Supplier<MineableBlockOptions> optionSupplier) {
        if (RULE_MAP.containsKey(block)) {
            throw new IllegalStateException("Block " + block + " is already registered");
        }
        RULE_MAP.put(block, optionSupplier);
    }

    public static MineableBlockOptions getOption(Block block) {
        final var supplier = RULE_MAP.get(block);
        return supplier != null ? supplier.get() : MineableBlockOptions.FALSE;
    }

}
