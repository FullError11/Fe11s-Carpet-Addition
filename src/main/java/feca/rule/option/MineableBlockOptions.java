package feca.rule.option;

import feca.util.EnchantmentHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

public enum MineableBlockOptions {
    FALSE,
    TRUE,
    SILK_TOUCH;

    /// @apiNote 仅检查附魔，调用者需手动检查 tool 是否可挖掘目标方块
    public boolean mineable(Level level, ItemStack tool) {
        return switch (this) {
            case FALSE -> false;
            case TRUE -> true;
            case SILK_TOUCH -> EnchantmentHelper.has(level.registryAccess(), tool, Enchantments.SILK_TOUCH);
        };
    }
}
