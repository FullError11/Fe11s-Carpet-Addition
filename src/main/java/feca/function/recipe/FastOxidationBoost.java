package feca.function.recipe;

import feca.recipe.RecipeHandleList;
import feca.registry.RuleChangeCallbackRegistry;
import feca.rule.Rules;
import feca.rule.util.RuleImpl;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.block.WeatheringCopperCollection;

public class FastOxidationBoost implements RuleImpl {
    private static final RecipeHandleList<ShapelessRecipe> RECIPE_HANDLES;

    public static boolean isEnabled() { return FastOxidation.isEnabled() && Rules.Recipe.fastOxidationBoost; }

    static {
        RECIPE_HANDLES = FastOxidation.registerBlocks("waxed", WeatheringCopperCollection::waxed);

        applyRuleState(isEnabled());
        RuleChangeCallbackRegistry.registerFor(FastOxidationBoost.class, FastOxidationBoost::applyRuleState, Boolean.class);
    }

    private static void applyRuleState(boolean enable) {
        if (enable) RECIPE_HANDLES.enable();
        else RECIPE_HANDLES.disable();
    }
}
