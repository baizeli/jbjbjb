package miku.united_as_one.genesis.client.compat.jei;

import io.redspace.ironsspellbooks.registries.ItemRegistry;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.block.BlockRegistry;
import miku.united_as_one.genesis.content.block.cauldron.ArcaneCauldronRecipe;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

public class ArcaneCauldronRecipeCategory implements IRecipeCategory<ArcaneCauldronRecipe> {
    public static final RecipeType<ArcaneCauldronRecipe> RECIPE_TYPE =
            RecipeType.create(Genesis.MOD_ID, "arcane_cauldron", ArcaneCauldronRecipe.class);

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawable arrow;
    private final IDrawable plus;

    public ArcaneCauldronRecipeCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(170, 92);
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(BlockRegistry.ARCANE_CAULDRON.get()));
        this.arrow = guiHelper.getRecipeArrow();
        this.plus = guiHelper.getRecipePlusSign();
    }

    @Override
    public RecipeType<ArcaneCauldronRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("block." + Genesis.MOD_ID + ".arcane_cauldron");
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
    public void setRecipe(IRecipeLayoutBuilder builder, ArcaneCauldronRecipe recipe, IFocusGroup focuses) {
        var fluids = recipe.getFluids();
        var ingredients = recipe.getIngredients();
        int fluidX = 6;
        int fluidY = 10;
        for (int i = 0; i < fluids.size(); i++) {
            FluidStack fluid = fluids.get(i);
            var slot = builder.addSlot(RecipeIngredientRole.INPUT, fluidX, fluidY + i * 18)
                    .setStandardSlotBackground()
                    .setFluidRenderer(Math.max(1000, fluid.getAmount()), false, 16, 16)
                    .addRichTooltipCallback((recipeSlotView, tooltip) ->
                            tooltip.add(Component.translatable("jei." + Genesis.MOD_ID + ".arcane_cauldron.fluid", fluid.getAmount())));

            if (fluid.hasTag()) {
                slot.addFluidStack(fluid.getFluid(), fluid.getAmount(), fluid.getTag());
            } else {
                slot.addFluidStack(fluid.getFluid(), fluid.getAmount());
            }
        }

        int ingredientX = 30;
        int ingredientY = 20;
        for (int i = 0; i < ingredients.size(); i++) {
            Ingredient ingredient = ingredients.get(i);
            builder.addSlot(RecipeIngredientRole.INPUT, ingredientX + (i % 3) * 18, ingredientY + (i / 3) * 18)
                    .setStandardSlotBackground()
                    .addIngredients(ingredient);
        }

        builder.addSlot(RecipeIngredientRole.INPUT, 99, 54)
                .setStandardSlotBackground()
                .addItemStack(new ItemStack(ItemRegistry.ARCANE_ESSENCE.get(), Math.min(recipe.getEssenceCost(), 64)))
                .addRichTooltipCallback((recipeSlotView, tooltip) ->
                        tooltip.add(Component.translatable("jei." + Genesis.MOD_ID + ".arcane_cauldron.essence", recipe.getEssenceCost())));

        builder.addSlot(RecipeIngredientRole.OUTPUT, 142, 38)
                .setOutputSlotBackground()
                .addItemStack(recipe.getResultItem(null));
    }

    @Override
    public void draw(ArcaneCauldronRecipe recipe, mezz.jei.api.gui.ingredient.IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        icon.draw(guiGraphics, 99, 22);
        plus.draw(guiGraphics, 84, 40);
        arrow.draw(guiGraphics, 115, 38);
    }
}
