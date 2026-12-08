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

public class SmeltingGlassIntoQuartz implements RuleImpl {
    private static final RecipeHandle<SmeltingRecipe> HANDLE;

    public static boolean isEnabled() {
        return Rules.Recipe.smeltingGlassIntoQuartz;
    }

    static {
        HANDLE = FeCARecipeManager.register("smelting_glass_into_quartz",
                CookingRecipeBuilder.smelting(
                        CookingBookCategory.MISC, Items.GLASS, Items.QUARTZ, 0.1F
                ).build()
        );
        applyRuleState(isEnabled());
        RuleChangeCallbackRegistry.registerFor(SmeltingGlassIntoQuartz.class, SmeltingGlassIntoQuartz::applyRuleState, Boolean.class);
    }

    private static void applyRuleState(boolean enable) {
        if (enable) HANDLE.enable();
        else HANDLE.disable();
    }
}
