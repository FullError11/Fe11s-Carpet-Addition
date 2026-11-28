package feca.function.recipe;

import feca.recipe.FeCARecipeManager;
import feca.recipe.RecipeHandle;
import feca.recipe.builder.CookingRecipeBuilder;
import feca.registry.RuleChangeCallbackRegistry;
import feca.rule.Rules;
import feca.rule.util.RuleImpl;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.SmeltingRecipe;

public class SmeltableSlimeBlock implements RuleImpl {
    private static final RecipeHandle<SmeltingRecipe> HANDLE;

    public static boolean isEnabled() {
        return Rules.Recipe.smeltableSlimeBlock;
    }

    static {
        HANDLE = FeCARecipeManager.register("smeltable_slime_block",
                CookingRecipeBuilder.smelting(CookingBookCategory.MISC,
                        Items.SLIME_BLOCK, Items.HONEY_BLOCK, 0.1F).build());
        applyRuleState(isEnabled());
        RuleChangeCallbackRegistry.registerFor(SmeltableSlimeBlock.class, SmeltableSlimeBlock::applyRuleState, Boolean.class);
    }

    private static void applyRuleState(boolean enable) {
        if (enable) HANDLE.enable();
        else HANDLE.disable();
    }
}
