package miku.united_as_one.genesis.content.block.workbench;

import miku.united_as_one.genesis.workbench.registry.RecipeTypeRegistry;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import org.jetbrains.annotations.Nullable;

/** Only exists on the server. Refresh before reads so another viewer cannot take an obsolete result. */
final class WorkbenchResultSlot extends ResultSlot {
    private final ArcaneWorkbenchBlockEntity table;
    private final ResultContainer output;
    private int revision;
    @Nullable private RecipeManager manager;
    @Nullable private ArcaneWorkbenchRecipe recipe;

    WorkbenchResultSlot(Player player, ArcaneWorkbenchBlockEntity table, ResultContainer output, int x, int y) {
        super(player, table, output, 0, x, y);
        this.table = table;
        this.output = output;
    }

    @Override
    public ItemStack getItem() {
        var level = table.getLevel();
        if (level == null || table.isRemoved()) return ItemStack.EMPTY;
        RecipeManager current = level.getRecipeManager();
        if (manager != current || revision != table.revision()) {
            manager = current;
            revision = table.revision();
            recipe = table.occupied() != 0 && table.hasEnoughEssence()
                    ? manager.getRecipeFor(RecipeTypeRegistry.ARCANE_WORKBENCH.get(), table, level).orElse(null)
                    : null;
            output.setRecipeUsed(recipe);
            output.setItem(0, recipe == null ? ItemStack.EMPTY : recipe.assemble(table, level.registryAccess()));
        }
        return super.getItem();
    }

    @Override
    public void onTake(Player player, ItemStack stack) {
        ArcaneWorkbenchRecipe taken = recipe;
        if (taken == null) return;
        checkTakeAchievements(stack);
        table.craft(player, taken);
    }
}
