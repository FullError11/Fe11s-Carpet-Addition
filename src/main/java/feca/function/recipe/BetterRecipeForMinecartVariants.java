package feca.function.recipe;

import feca.recipe.FeCARecipeManager;
import feca.recipe.RecipeHandle;
import feca.recipe.RecipeHandleList;
import feca.recipe.builder.ShapedRecipeBuilder;
import feca.registry.RuleChangeCallbackRegistry;
import feca.rule.Rules;
import feca.rule.util.RuleImpl;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.ShapedRecipe;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public class BetterRecipeForMinecartVariants implements RuleImpl {
    private static final RecipeHandleList<ShapedRecipe> HANDLES;

    public static boolean isEnabled() { return Rules.Recipe.betterRecipeForMinecartVariants; }

    static {
        HANDLES = RecipeHandleList.of(
                registerUpLevelRecipe("chest",   Items.CHEST_MINECART,   Items.CHEST),
                registerUpLevelRecipe("furnace", Items.FURNACE_MINECART, Items.FURNACE),
                registerUpLevelRecipe("hopper",  Items.HOPPER_MINECART,  Items.HOPPER),
                registerUpLevelRecipe("tnt",     Items.TNT_MINECART,     Items.TNT)
        );

        applyRuleState(isEnabled());
        RuleChangeCallbackRegistry.registerFor(BetterRecipeForMinecartVariants.class, BetterRecipeForMinecartVariants::applyRuleState, Boolean.class);
    }

    private static @NonNull RecipeHandle<ShapedRecipe> registerUpLevelRecipe(String path, @NonNull Item output, @Nullable Item core) {
        return FeCARecipeManager.register("better_minecart_variant_recipe/" + path,
                ShapedRecipeBuilder.shaped(CraftingBookCategory.MISC, output)
                        .pattern("XOX")
                        .pattern("XXX")
                        .define('X', Items.IRON_INGOT)
                        .define('O', core)
                        .build()
        );
    }

    private static void applyRuleState(boolean enable) {
        if (enable) HANDLES.enable();
        else HANDLES.disable();
    }
}
