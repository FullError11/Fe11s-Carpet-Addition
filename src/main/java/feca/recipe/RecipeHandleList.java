package feca.recipe;

import net.minecraft.world.item.crafting.Recipe;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.NonNull;

import java.util.Iterator;
import java.util.List;

public class RecipeHandleList<T extends Recipe<?>> implements Handle, Iterable<RecipeHandle<T>> {
    private final List<RecipeHandle<T>> recipes;

    private RecipeHandleList(@NonNull List<RecipeHandle<T>> recipes) {
        if (recipes.isEmpty()) {
            throw new IllegalStateException("Recipe list is empty");
        }
        this.recipes = recipes;
    }

    @SafeVarargs
    @Contract("_ -> new")
    public static <T extends Recipe<?>> @NonNull RecipeHandleList<T> of(RecipeHandle<T>... handles) {
        return new RecipeHandleList<>(List.of(handles));
    }

    public static <T extends Recipe<?>> @NonNull RecipeHandleList<T> from(List<RecipeHandle<T>> handles) {
        return new RecipeHandleList<>(handles);
    }

    @Override
    public void enable() {
        if (FeCARecipeManager.enableAll(recipes)) {
            FeCARecipeManager.refreshSafe();
        }
    }

    @Override
    public void disable() {
        if (FeCARecipeManager.disableAll(recipes)) {
            FeCARecipeManager.refreshSafe();
        }
    }

    @Override
    public boolean isEnabled() {
        return recipes.getFirst().isEnabled();
    }

    @Override
    public @NonNull Iterator<RecipeHandle<T>> iterator() {
        return recipes.iterator();
    }
}
