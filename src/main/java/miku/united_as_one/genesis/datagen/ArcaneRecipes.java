package miku.united_as_one.genesis.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import io.redspace.ironsspellbooks.registries.RecipeRegistry;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.recipe.RecipeSerializerRegistry;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

final class ArcaneRecipes extends RecipeProvider {
    private static final String INK = "genius_genesis:innate_ink";
    private static final String BOTTLE = "minecraft:glass_bottle";

    ArcaneRecipes(PackOutput output) {
        super(output);
    }

    @Override
    protected void buildRecipes(Consumer<FinishedRecipe> output) {
        output.accept(new Recipe("arcane_cauldron/test_diamond", RecipeSerializerRegistry.ARCANE_CAULDRON.get(), json -> {
            json.add("ingredients", single(item("minecraft:diamond")));
            json.add("fluids", single(fluid("minecraft:water", 250)));
            json.addProperty("essence", 1);
            json.add("result", item("minecraft:emerald"));
        }));
        output.accept(new Recipe("arcane_workbench/test_recipe", RecipeSerializerRegistry.ARCANE_WORKBENCH.get(), json -> {
            json.addProperty("category", "misc");
            JsonArray pattern = new JsonArray();
            pattern.add("  A  ");
            pattern.add(" ABA ");
            pattern.add("ACBCA");
            pattern.add(" ABA ");
            pattern.add("  A  ");
            json.add("pattern", pattern);
            JsonObject key = new JsonObject();
            key.add("A", item("minecraft:iron_ingot"));
            key.add("B", item("minecraft:diamond"));
            key.add("C", item("minecraft:emerald"));
            json.add("key", key);
            json.add("result", item("minecraft:netherite_ingot"));
            json.addProperty("show_notification", true);
        }));
        output.accept(new Recipe("alchemist_cauldron/fill_innate_ink",
                RecipeRegistry.ALCHEMIST_CAULDRON_FILL_SERIALIZER.get(), json -> transfer(json, INK, BOTTLE)));
        output.accept(new Recipe("alchemist_cauldron/empty_innate_ink",
                RecipeRegistry.ALCHEMIST_CAULDRON_EMPTY_SERIALIZER.get(), json -> transfer(json, BOTTLE, INK)));
        output.accept(new Recipe("alchemist_cauldron/brew_innate_ink",
                RecipeRegistry.ALCHEMIST_CAULDRON_BREW_SERIALIZER.get(), json -> {
                    json.add("base_fluid", fluid("irons_spellbooks:legendary_ink", 1000));
                    json.add("input", item("genius_genesis:celestial_source_crystal"));
                    json.add("results", single(fluid(INK, 250)));
                }));
    }

    private static void transfer(JsonObject json, String input, String output) {
        json.add("fluid", fluid(INK, 250));
        json.add("input", item(input));
        var result = item(output);
        result.addProperty("count", 1);
        json.add("result", result);
    }

    private static JsonArray single(JsonObject value) {
        JsonArray result = new JsonArray();
        result.add(value);
        return result;
    }

    private static JsonObject fluid(String name, int amount) {
        JsonObject json = new JsonObject();
        json.addProperty("Amount", amount);
        json.addProperty("FluidName", name);
        return json;
    }

    private static JsonObject item(String name) {
        JsonObject json = new JsonObject();
        json.addProperty("item", name);
        return json;
    }

    private record Recipe(String path, RecipeSerializer<?> serializer, Consumer<JsonObject> writer) implements FinishedRecipe {
        @Override public void serializeRecipeData(JsonObject json) { writer.accept(json); }
        @Override public ResourceLocation getId() { return Genesis.id(path); }
        @Override public RecipeSerializer<?> getType() { return serializer; }
        @Override @Nullable public JsonObject serializeAdvancement() { return null; }
        @Override @Nullable public ResourceLocation getAdvancementId() { return null; }
    }
}
