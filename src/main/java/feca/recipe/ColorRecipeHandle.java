package feca.recipe;

import feca.util.ColorCollectionUtils;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.ColorCollection;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.function.Function;

public class ColorRecipeHandle<T extends Recipe<?>> implements Handle, Iterable<RecipeHandle<T>> {
    final ColorCollection<RecipeHandle<T>> recipes;

    public ColorRecipeHandle(ColorCollection<RecipeHandle<T>> recipes) {
        this.recipes = recipes;
    }

    @Contract("_ -> new")
    public static <T extends Recipe<?>> @NonNull ColorRecipeHandle<T> ofColors(Function<DyeColor, RecipeHandle<T>> factory) {
        var list = new ArrayList<RecipeHandle<T>>(ColorCollectionUtils.COLOR_COUNT);

        for (int i = 0; i < ColorCollectionUtils.COLOR_COUNT; i++) {
            list.add(factory.apply(ColorCollectionUtils.colorAt(i)));
        }

        return new ColorRecipeHandle<>(ColorCollectionUtils.fromList(list));
    }

    @Override
    public void enable() {
        if (FeCARecipeManager.enableAll(recipes.asList())) {
            FeCARecipeManager.refreshSafe();
        }
    }

    @Override
    public void disable() {
        if (FeCARecipeManager.disableAll(recipes.asList())) {
            FeCARecipeManager.refreshSafe();
        }
    }

    @Override
    public boolean isEnabled() {
        return recipes.white().isEnabled();
    }

    @Override
    public @NonNull Iterator<RecipeHandle<T>> iterator() {
        return recipes.asList().iterator();
    }
}
