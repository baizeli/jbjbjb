package miku.united_as_one.genesis.content.block.workbench;

import miku.united_as_one.genesis.workbench.registry.RecipeSerializerRegistry;
import miku.united_as_one.genesis.workbench.registry.RecipeTypeRegistry;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeHooks;

public class ArcaneWorkbenchRecipe implements Recipe<CraftingContainer> {
    private final WorkbenchPattern pattern;

    private final ResourceLocation id;
    private final String group;
    private final CraftingBookCategory category;
    private final int width;
    private final int height;
    private final NonNullList<Ingredient> recipeItems;
    private final ItemStack result;
    private final boolean showNotification;

    public ArcaneWorkbenchRecipe(ResourceLocation id, String group, CraftingBookCategory category, int width, int height,
                                 NonNullList<Ingredient> recipeItems, ItemStack result, boolean showNotification) {
        if (width <= 0 || width > ArcaneWorkbenchBlockEntity.GRID_WIDTH
                || height <= 0 || height > ArcaneWorkbenchBlockEntity.GRID_HEIGHT
                || recipeItems.size() != width * height || result.isEmpty() || result.getCount() > result.getMaxStackSize()) {
            throw new IllegalArgumentException("Invalid workbench recipe " + id);
        }
        this.pattern = new WorkbenchPattern(width, recipeItems);
        this.id = id;
        this.group = group;
        this.category = category;
        this.width = width;
        this.height = height;
        this.recipeItems = recipeItems;
        this.result = result;
        this.showNotification = showNotification;
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        return container.getWidth() <= ArcaneWorkbenchBlockEntity.GRID_WIDTH
                && container.getHeight() <= ArcaneWorkbenchBlockEntity.GRID_HEIGHT
                && canCraftInDimensions(container.getWidth(), container.getHeight())
                && pattern.matches(container);
    }

    public int requiredEssence() {
        return pattern.size() * ArcaneWorkbenchBlockEntity.ESSENCE_PER_INGREDIENT;
    }

    ItemStack result() {
        return result;
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess registryAccess) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= this.width && height >= this.height;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registryAccess) {
        return result.copy();
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return RecipeSerializerRegistry.ARCANE_WORKBENCH.get();
    }

    @Override
    public RecipeType<?> getType() {
        return RecipeTypeRegistry.ARCANE_WORKBENCH.get();
    }

    @Override
    public String getGroup() {
        return group;
    }

    public CraftingBookCategory category() {
        return category;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return recipeItems;
    }

    @Override
    public boolean showNotification() {
        return showNotification;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    @Override
    public boolean isIncomplete() {
        for (var ingredient : recipeItems) {
            if (!ingredient.isEmpty() && ForgeHooks.hasNoElements(ingredient)) return true;
        }
        return false;
    }
}
