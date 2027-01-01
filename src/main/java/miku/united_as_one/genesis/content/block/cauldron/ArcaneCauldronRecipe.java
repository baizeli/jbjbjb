package miku.united_as_one.genesis.content.block.cauldron;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mojang.serialization.JsonOps;
import io.redspace.ironsspellbooks.api.backwards_compat.FluidHelper;
import miku.united_as_one.genesis.content.recipe.RecipeSerializerRegistry;
import miku.united_as_one.genesis.content.recipe.RecipeTypeRegistry;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

import static io.redspace.ironsspellbooks.registries.ItemRegistry.ARCANE_ESSENCE;

public class ArcaneCauldronRecipe implements Recipe<ArcaneCauldronRecipe.Input> {
    public static final int MAX_INGREDIENTS = 9;
    public static final int MAX_FLUIDS = 4;

    private final ResourceLocation id;
    private final NonNullList<Ingredient> ingredients;
    private final List<FluidStack> fluids;
    private final int essenceCost;
    private final ItemStack result;

    public ArcaneCauldronRecipe(ResourceLocation id, NonNullList<Ingredient> ingredients, List<FluidStack> fluids, int essenceCost, ItemStack result) {
        if (ingredients.isEmpty() || ingredients.size() > MAX_INGREDIENTS || fluids.isEmpty()
                || fluids.size() > MAX_FLUIDS || essenceCost <= 0 || result.isEmpty()
                || result.getCount() > result.getMaxStackSize()) {
            throw new IllegalArgumentException("Invalid arcane cauldron recipe " + id);
        }
        this.id = id;
        this.ingredients = NonNullList.withSize(ingredients.size(), Ingredient.EMPTY);
        for (int i = 0; i < ingredients.size(); i++) {
            this.ingredients.set(i, ingredients.get(i));
        }
        this.fluids = combineFluids(id, fluids);
        this.essenceCost = essenceCost;
        this.result = result.copy();
    }

    private static List<FluidStack> combineFluids(ResourceLocation id, List<FluidStack> fluids) {
        List<FluidStack> combined = new ArrayList<>(fluids.size());
        int remaining = CauldronFluids.CAPACITY;
        for (FluidStack fluid : fluids) {
            if (fluid.isEmpty() || fluid.getAmount() > remaining) {
                throw new IllegalArgumentException("Invalid fluid volume in " + id);
            }
            remaining -= fluid.getAmount();
            FluidStack match = null;
            for (FluidStack existing : combined) {
                if (FluidHelper.isSameFluidSameComponents(fluid, existing)) {
                    match = existing;
                    break;
                }
            }
            if (match == null) combined.add(fluid.copy());
            else match.grow(fluid.getAmount());
        }
        return List.copyOf(combined);
    }

    @Override
    public boolean matches(Input input, Level level) {
        if (!input.catalyst().is(ARCANE_ESSENCE.get()) || input.catalyst().getCount() < essenceCost
                || input.items().size() > MAX_INGREDIENTS) return false;
        int occupied = 0;
        for (int slot = 0; slot < input.items().size(); slot++) {
            if (!input.items().get(slot).isEmpty()) occupied |= 1 << slot;
        }
        return hasRequiredFluids(input.fluids()) && outputSlot(input.items(), occupied) >= 0;
    }

    int match(NonNullList<ItemStack> items, int occupied, CauldronFluids inventory, ItemStack essence) {
        if (essence.getCount() < essenceCost || !inventory.containsAll(fluids)) return -1;
        return outputSlot(items, occupied);
    }

    void consumeFluids(CauldronFluids inventory) {
        inventory.consume(fluids);
    }

    private int outputSlot(NonNullList<ItemStack> items, int occupied) {
        if (Integer.bitCount(occupied) != ingredients.size()) return -1;
        if (ingredients.size() == 1) {
            int slot = Integer.numberOfTrailingZeros(occupied);
            return ingredients.get(0).test(items.get(slot)) ? slot : -1;
        }
        int[] candidates = new int[ingredients.size()];
        for (int i = 0; i < ingredients.size(); i++) {
            Ingredient ingredient = ingredients.get(i);
            for (int slots = occupied; slots != 0; slots &= slots - 1) {
                int slot = Integer.numberOfTrailingZeros(slots);
                if (ingredient.test(items.get(slot))) candidates[i] |= 1 << slot;
            }
            if (candidates[i] == 0) return -1;
        }
        return IngredientAssignment.outputSlot(candidates);
    }

    public boolean hasRequiredFluids(List<FluidStack> availableFluids) {
        for (FluidStack required : fluids) {
            int needed = required.getAmount();
            for (FluidStack available : availableFluids) {
                if (FluidHelper.isSameFluidSameComponents(required, available)) {
                    needed -= available.getAmount();
                    if (needed <= 0) break;
                }
            }
            if (needed > 0) return false;
        }
        return true;
    }

    @Override
    public ItemStack assemble(Input input, RegistryAccess registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= ingredients.size();
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return result.copy();
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return RecipeSerializerRegistry.ARCANE_CAULDRON.get();
    }

    @Override
    public RecipeType<?> getType() {
        return RecipeTypeRegistry.ARCANE_CAULDRON.get();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> copy = NonNullList.withSize(ingredients.size(), Ingredient.EMPTY);
        for (int i = 0; i < ingredients.size(); i++) {
            copy.set(i, ingredients.get(i));
        }
        return copy;
    }

    public List<FluidStack> getFluids() {
        return fluids.stream().map(FluidStack::copy).toList();
    }

    public int getEssenceCost() {
        return essenceCost;
    }

    public record Input(NonNullList<ItemStack> items, List<FluidStack> fluids, ItemStack catalyst) implements Container {
        @Override
        public int getContainerSize() {
            return items.size();
        }

        @Override
        public boolean isEmpty() {
            for (ItemStack stack : items) if (!stack.isEmpty()) return false;
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {
            return slot >= 0 && slot < items.size() ? items.get(slot) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
        }

        @Override
        public void setChanged() {
        }

        @Override
        public boolean stillValid(Player player) {
            return false;
        }

        @Override
        public void clearContent() {
        }
    }

    public static class Serializer implements RecipeSerializer<ArcaneCauldronRecipe> {
        @Override
        public ArcaneCauldronRecipe fromJson(ResourceLocation recipeId, JsonObject json) {
            JsonArray ingredientArray = GsonHelper.getAsJsonArray(json, "ingredients");
            if (ingredientArray.isEmpty()) {
                throw new JsonSyntaxException("Arcane cauldron recipes require at least one ingredient");
            }
            if (ingredientArray.size() > MAX_INGREDIENTS) {
                throw new JsonSyntaxException("Arcane cauldron recipes support at most " + MAX_INGREDIENTS + " ingredients");
            }

            NonNullList<Ingredient> ingredients = NonNullList.withSize(ingredientArray.size(), Ingredient.EMPTY);
            for (int i = 0; i < ingredientArray.size(); i++) {
                ingredients.set(i, Ingredient.fromJson(ingredientArray.get(i), false));
            }

            JsonArray fluidArray = GsonHelper.getAsJsonArray(json, "fluids");
            if (fluidArray.isEmpty()) {
                throw new JsonSyntaxException("Arcane cauldron recipes require at least one fluid");
            }
            if (fluidArray.size() > MAX_FLUIDS) {
                throw new JsonSyntaxException("Arcane cauldron recipes support at most " + MAX_FLUIDS + " fluids");
            }

            List<FluidStack> fluids = new ArrayList<>();
            for (JsonElement element : fluidArray) {
                FluidStack fluid = FluidStack.CODEC.decode(JsonOps.INSTANCE, element)
                        .getOrThrow(false, message -> {
                        })
                        .getFirst();
                if (fluid.isEmpty()) {
                    throw new JsonSyntaxException("Arcane cauldron recipe fluid cannot be empty");
                }
                fluids.add(fluid);
            }

            int essenceCost = GsonHelper.getAsInt(json, "essence", 1);
            if (essenceCost <= 0) {
                throw new JsonSyntaxException("Arcane cauldron essence cost must be positive");
            }

            ItemStack result = CraftingHelper.getItemStack(GsonHelper.getAsJsonObject(json, "result"), true, true);
            if (result.isEmpty()) {
                throw new JsonSyntaxException("Arcane cauldron recipe result cannot be empty");
            }

            return new ArcaneCauldronRecipe(recipeId, ingredients, fluids, essenceCost, result);
        }

        @Override
        public ArcaneCauldronRecipe fromNetwork(ResourceLocation recipeId, FriendlyByteBuf buffer) {
            int ingredientCount = buffer.readVarInt();
            if (ingredientCount < 1 || ingredientCount > MAX_INGREDIENTS) {
                throw new IllegalArgumentException("Invalid cauldron ingredient count " + ingredientCount);
            }
            NonNullList<Ingredient> ingredients = NonNullList.withSize(ingredientCount, Ingredient.EMPTY);
            for (int i = 0; i < ingredientCount; i++) {
                ingredients.set(i, Ingredient.fromNetwork(buffer));
            }

            int fluidCount = buffer.readVarInt();
            if (fluidCount < 1 || fluidCount > MAX_FLUIDS) {
                throw new IllegalArgumentException("Invalid cauldron fluid count " + fluidCount);
            }
            List<FluidStack> fluids = new ArrayList<>(fluidCount);
            for (int i = 0; i < fluidCount; i++) {
                fluids.add(FluidStack.readFromPacket(buffer));
            }

            int essenceCost = buffer.readVarInt();
            ItemStack result = buffer.readItem();
            return new ArcaneCauldronRecipe(recipeId, ingredients, fluids, essenceCost, result);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, ArcaneCauldronRecipe recipe) {
            buffer.writeVarInt(recipe.ingredients.size());
            for (Ingredient ingredient : recipe.ingredients) {
                ingredient.toNetwork(buffer);
            }

            buffer.writeVarInt(recipe.fluids.size());
            for (FluidStack fluid : recipe.fluids) {
                fluid.writeToPacket(buffer);
            }

            buffer.writeVarInt(recipe.essenceCost);
            buffer.writeItem(recipe.result);
        }
    }
}
