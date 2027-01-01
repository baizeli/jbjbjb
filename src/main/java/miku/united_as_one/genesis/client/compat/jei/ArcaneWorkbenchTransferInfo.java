package miku.united_as_one.genesis.client.compat.jei;

import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import miku.united_as_one.genesis.content.block.workbench.ArcaneWorkbenchBlockEntity;
import miku.united_as_one.genesis.content.block.workbench.ArcaneWorkbenchMenu;
import miku.united_as_one.genesis.content.block.workbench.ArcaneWorkbenchRecipe;
import miku.united_as_one.genesis.content.block.workbench.MenuTypeRegistry;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ArcaneWorkbenchTransferInfo implements IRecipeTransferInfo<ArcaneWorkbenchMenu, ArcaneWorkbenchRecipe> {
    @Override
    public Class<? extends ArcaneWorkbenchMenu> getContainerClass() {
        return ArcaneWorkbenchMenu.class;
    }

    @Override
    public Optional<MenuType<ArcaneWorkbenchMenu>> getMenuType() {
        return Optional.of(MenuTypeRegistry.ARCANE_WORKBENCH.get());
    }

    @Override
    public RecipeType<ArcaneWorkbenchRecipe> getRecipeType() {
        return ArcaneWorkbenchRecipeCategory.RECIPE_TYPE;
    }

    @Override
    public boolean canHandle(ArcaneWorkbenchMenu container, ArcaneWorkbenchRecipe recipe) {
        return recipe.getWidth() <= ArcaneWorkbenchBlockEntity.GRID_WIDTH
                && recipe.getHeight() <= ArcaneWorkbenchBlockEntity.GRID_HEIGHT;
    }

    @Override
    public List<Slot> getRecipeSlots(ArcaneWorkbenchMenu container, ArcaneWorkbenchRecipe recipe) {
        var ingredients = recipe.getIngredients();
        List<Slot> slots = new ArrayList<>(ArcaneWorkbenchBlockEntity.TOTAL_SLOTS);
        int used = 0;
        for (int i = 0; i < ingredients.size(); i++) {
            if (ingredients.get(i).isEmpty()) continue;
            int cell = ArcaneWorkbenchRecipeCategory.gridIndex(recipe, i);
            slots.add(container.getSlot(ArcaneWorkbenchMenu.GRID_START + cell));
            used |= 1 << cell;
        }
        slots.add(container.getSlot(ArcaneWorkbenchMenu.ESSENCE_MENU_SLOT));
        // JEI assigns each visible input in order, then clears unused cells back to the inventory.
        for (int cell = 0; cell < ArcaneWorkbenchBlockEntity.GRID_SIZE; cell++) {
            if ((used & (1 << cell)) == 0) slots.add(container.getSlot(ArcaneWorkbenchMenu.GRID_START + cell));
        }
        return slots;
    }

    @Override
    public List<Slot> getInventorySlots(ArcaneWorkbenchMenu container, ArcaneWorkbenchRecipe recipe) {
        return List.copyOf(container.slots.subList(ArcaneWorkbenchMenu.INVENTORY_START, ArcaneWorkbenchMenu.HOTBAR_END_EXCLUSIVE));
    }

    @Override
    public boolean requireCompleteSets(ArcaneWorkbenchMenu container, ArcaneWorkbenchRecipe recipe) {
        // JEI caps *every* counted input to the smallest stack limit in complete-set mode.
        // Keep JEI's missing-input check, but let each slot accept its own count for e.g. buckets.
        int limit = container.getSlot(ArcaneWorkbenchMenu.ESSENCE_MENU_SLOT).getMaxStackSize();
        for (var ingredient : recipe.getIngredients()) {
            for (var choice : ingredient.getItems()) {
                if (choice.getMaxStackSize() < limit) return false;
            }
        }
        return true;
    }
}
