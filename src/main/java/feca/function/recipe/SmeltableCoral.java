package feca.function.recipe;

import feca.recipe.FeCARecipeManager;
import feca.recipe.RecipeHandle;
import feca.recipe.RecipeHandleList;
import feca.recipe.builder.CookingRecipeBuilder;
import feca.registry.RuleChangeCallbackRegistry;
import feca.rule.Rules;
import feca.rule.util.RuleImpl;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import org.jspecify.annotations.NonNull;

import java.util.stream.Stream;

public class SmeltableCoral implements RuleImpl {
    private static final RecipeHandleList<SmeltingRecipe> RECIPE_HANDLES;
    public static boolean isEnabled() {
        return Rules.Recipe.smeltableCoral;
    }

    static {
        record CoralPair(String name, Item alive, Item dead) {
            @NonNull RecipeHandle<SmeltingRecipe> registerRecipe() {
                var recipe = CookingRecipeBuilder.smelting(CookingBookCategory.MISC, alive(), dead(), 0.1F)
                        .build();
                return FeCARecipeManager.register("smeltable_coral/" + name(), recipe);
            }
        }

        final var corals = Stream.of(
                // 珊瑚
                new CoralPair("tube",   Items.TUBE_CORAL,   Items.DEAD_TUBE_CORAL),
                new CoralPair("brain",  Items.BRAIN_CORAL,  Items.DEAD_BRAIN_CORAL),
                new CoralPair("bubble", Items.BUBBLE_CORAL, Items.DEAD_BUBBLE_CORAL),
                new CoralPair("fire",   Items.FIRE_CORAL,   Items.DEAD_FIRE_CORAL),
                new CoralPair("horn",   Items.HORN_CORAL,   Items.DEAD_HORN_CORAL),
                // 珊瑚块
                new CoralPair("tube_block",   Items.TUBE_CORAL_BLOCK,   Items.DEAD_TUBE_CORAL_BLOCK),
                new CoralPair("brain_block",  Items.BRAIN_CORAL_BLOCK,  Items.DEAD_BRAIN_CORAL_BLOCK),
                new CoralPair("bubble_block", Items.BUBBLE_CORAL_BLOCK, Items.DEAD_BUBBLE_CORAL_BLOCK),
                new CoralPair("fire_block",   Items.FIRE_CORAL_BLOCK,   Items.DEAD_FIRE_CORAL_BLOCK),
                new CoralPair("horn_block",   Items.HORN_CORAL_BLOCK,   Items.DEAD_HORN_CORAL_BLOCK),
                // 珊瑚扇
                new CoralPair("tube_fan",   Items.TUBE_CORAL_FAN,   Items.DEAD_TUBE_CORAL_FAN),
                new CoralPair("brain_fan",  Items.BRAIN_CORAL_FAN,  Items.DEAD_BRAIN_CORAL_FAN),
                new CoralPair("bubble_fan", Items.BUBBLE_CORAL_FAN, Items.DEAD_BUBBLE_CORAL_FAN),
                new CoralPair("fire_fan",   Items.FIRE_CORAL_FAN,   Items.DEAD_FIRE_CORAL_FAN),
                new CoralPair("horn_fan",   Items.HORN_CORAL_FAN,   Items.DEAD_HORN_CORAL_FAN)
        );

        RECIPE_HANDLES = RecipeHandleList.from(corals.map(CoralPair::registerRecipe).toList());

        applyRuleState(isEnabled());
        RuleChangeCallbackRegistry.registerFor(SmeltableCoral.class, SmeltableCoral::applyRuleState, Boolean.class);
    }

    private static void applyRuleState(boolean enable) {
        if (enable) RECIPE_HANDLES.enable();
        else RECIPE_HANDLES.disable();
    }
}
