package miku.united_as_one.genesis.content.block.cauldron;

import com.google.common.collect.MapMaker;
import miku.united_as_one.genesis.content.recipe.RecipeTypeRegistry;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentMap;

/** Shared by cauldrons using the same active data pack. Old recipe managers are weak keys. */
final class CauldronRecipes {
    private static final ConcurrentMap<RecipeManager, CauldronRecipes> BOOKS = new MapMaker().weakKeys().makeMap();
    private final Set<Item> simple = Collections.newSetFromMap(new IdentityHashMap<>());
    private final List<Ingredient> custom = new ArrayList<>();
    private final List<List<ArcaneCauldronRecipe>> bySize = new ArrayList<>();

    private CauldronRecipes(RecipeManager manager) {
        for (int i = 0; i <= ArcaneCauldronRecipe.MAX_INGREDIENTS; i++) bySize.add(new ArrayList<>());
        for (var recipe : manager.getAllRecipesFor(RecipeTypeRegistry.ARCANE_CAULDRON.get())) {
            var ingredients = recipe.getIngredients();
            bySize.get(ingredients.size()).add(recipe);
            for (Ingredient ingredient : ingredients) {
                if (ingredient.isVanilla()) {
                    for (ItemStack stack : ingredient.getItems()) simple.add(stack.getItem());
                } else {
                    // Custom Forge ingredients can examine stack NBT or capabilities.
                    custom.add(ingredient);
                }
            }
        }
    }

    static CauldronRecipes get(Level level) {
        return BOOKS.computeIfAbsent(level.getRecipeManager(), CauldronRecipes::new);
    }

    boolean accepts(ItemStack stack) {
        if (simple.contains(stack.getItem())) return true;
        for (int i = 0; i < custom.size(); i++) {
            if (custom.get(i).test(stack)) return true;
        }
        return false;
    }

    @Nullable Match find(NonNullList<ItemStack> items, int occupied, CauldronFluids fluids, ItemStack essence) {
        var recipes = bySize.get(Integer.bitCount(occupied));
        for (int i = 0; i < recipes.size(); i++) {
            ArcaneCauldronRecipe recipe = recipes.get(i);
            int slot = recipe.match(items, occupied, fluids, essence);
            if (slot >= 0) return new Match(recipe, slot);
        }
        return null;
    }

    record Match(ArcaneCauldronRecipe recipe, int slot) {
    }
}
