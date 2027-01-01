package miku.united_as_one.genesis.client.compat.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.client.gui.workbench.ArcaneWorkbenchScreen;
import miku.united_as_one.genesis.content.block.BlockRegistry;
import miku.united_as_one.genesis.content.recipe.RecipeTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

@JeiPlugin
public final class GenesisJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return Genesis.id("jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(
                new ArcaneCauldronRecipeCategory(registration.getJeiHelpers().getGuiHelper()),
                new ArcaneWorkbenchRecipeCategory(registration.getJeiHelpers().getGuiHelper())
        );
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addRecipeClickArea(ArcaneWorkbenchScreen.class, 128, 58, 22, 25,
                ArcaneWorkbenchRecipeCategory.RECIPE_TYPE);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        Level level = Minecraft.getInstance().level;
        if (level != null) {
            registration.addRecipes(
                    ArcaneCauldronRecipeCategory.RECIPE_TYPE,
                    level.getRecipeManager().getAllRecipesFor(RecipeTypeRegistry.ARCANE_CAULDRON.get())
            );
            registration.addRecipes(
                    ArcaneWorkbenchRecipeCategory.RECIPE_TYPE,
                    level.getRecipeManager().getAllRecipesFor(RecipeTypeRegistry.ARCANE_WORKBENCH.get())
            );
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(BlockRegistry.ARCANE_CAULDRON.get(), ArcaneCauldronRecipeCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(BlockRegistry.ARCANE_WORKBENCH.get(), ArcaneWorkbenchRecipeCategory.RECIPE_TYPE);
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(new ArcaneWorkbenchTransferInfo());
    }
}
