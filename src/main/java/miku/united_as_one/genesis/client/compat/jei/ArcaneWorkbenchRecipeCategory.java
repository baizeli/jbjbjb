package miku.united_as_one.genesis.client.compat.jei;

import io.redspace.ironsspellbooks.registries.ItemRegistry;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.block.BlockRegistry;
import miku.united_as_one.genesis.content.block.workbench.ArcaneWorkbenchBlockEntity;
import miku.united_as_one.genesis.content.block.workbench.ArcaneWorkbenchRecipe;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.Nullable;

public class ArcaneWorkbenchRecipeCategory implements IRecipeCategory<ArcaneWorkbenchRecipe> {
    public static final RecipeType<ArcaneWorkbenchRecipe> RECIPE_TYPE =
            RecipeType.create(Genesis.MOD_ID, "arcane_workbench", ArcaneWorkbenchRecipe.class);
    private static final ResourceLocation BACKGROUND = Genesis.id("textures/gui/jei/arcane_workbench_jei.png");

    private final IDrawable background;
    private final IDrawable icon;

    public ArcaneWorkbenchRecipeCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createDrawable(BACKGROUND, 0, 0, 176, 119);
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(BlockRegistry.ARCANE_WORKBENCH.get()));
    }

    @Override
    public RecipeType<ArcaneWorkbenchRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return ArcaneWorkbenchBlockEntity.TITLE;
    }

    @Nullable
    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Nullable
    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, ArcaneWorkbenchRecipe recipe, IFocusGroup focuses) {
        var ingredients = recipe.getIngredients();
        for (int i = 0; i < ingredients.size(); i++) {
            Ingredient ingredient = ingredients.get(i);
            if (ingredient.isEmpty()) continue;
            int cell = gridIndex(recipe, i);
            int col = cell % ArcaneWorkbenchBlockEntity.GRID_WIDTH;
            int row = cell / ArcaneWorkbenchBlockEntity.GRID_WIDTH;
            builder.addInputSlot(11 + col * 18, 14 + row * 18).addIngredients(ingredient);
        }
        int cost = recipe.requiredEssence();
        builder.addInputSlot(142, 77).setStandardSlotBackground()
                .addItemStack(new ItemStack(ItemRegistry.ARCANE_ESSENCE.get(), cost))
                .addRichTooltipCallback((slot, tooltip) -> tooltip.add(Component.translatable(
                        "jei.genius_genesis.arcane_workbench.essence", cost)));
        builder.addOutputSlot(142, 50).addItemStack(recipe.getResultItem(null));
    }

    static int gridIndex(ArcaneWorkbenchRecipe recipe, int ingredient) {
        int width = recipe.getWidth();
        int x = (ArcaneWorkbenchBlockEntity.GRID_WIDTH - width) / 2 + ingredient % width;
        int y = (ArcaneWorkbenchBlockEntity.GRID_HEIGHT - recipe.getHeight()) / 2 + ingredient / width;
        return y * ArcaneWorkbenchBlockEntity.GRID_WIDTH + x;
    }
}
