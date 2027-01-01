package miku.united_as_one.genesis.content.block.workbench;

import io.redspace.ironsspellbooks.registries.ItemRegistry;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.workbench.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;

import java.util.Collections;
import java.util.List;

/** Persistent inputs only. Each viewer owns a derived output and uses vanilla menu slot synchronization. */
public class ArcaneWorkbenchBlockEntity extends BaseContainerBlockEntity implements CraftingContainer {
    public static final int GRID_WIDTH = 5;
    public static final int GRID_HEIGHT = 5;
    public static final int GRID_SIZE = GRID_WIDTH * GRID_HEIGHT;
    public static final int ESSENCE_SLOT = GRID_SIZE;
    public static final int TOTAL_SLOTS = GRID_SIZE + 1;
    public static final int ESSENCE_PER_INGREDIENT = 2;
    public static final Component TITLE = Component.translatable("container." + Genesis.MOD_ID + ".arcane_workbench");

    private final NonNullList<ItemStack> items = NonNullList.withSize(TOTAL_SLOTS, ItemStack.EMPTY);
    private final List<ItemStack> grid = Collections.unmodifiableList(items.subList(0, GRID_SIZE));
    private int revision;
    private int occupied = -1;

    public ArcaneWorkbenchBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.ARCANE_WORKBENCH.get(), pos, state);
    }

    @Override
    public int getWidth() {
        return GRID_WIDTH;
    }

    @Override
    public int getHeight() {
        return GRID_HEIGHT;
    }

    @Override
    public List<ItemStack> getItems() {
        return grid;
    }

    @Override
    public void fillStackedContents(StackedContents contents) {
        for (int i = 0; i < GRID_SIZE; i++) contents.accountStack(items.get(i));
    }

    int revision() {
        return revision;
    }

    int occupied() {
        if (occupied < 0) occupied = WorkbenchPattern.scan(this);
        return occupied;
    }

    public int getRequiredEssence() {
        return Integer.bitCount(occupied()) * ESSENCE_PER_INGREDIENT;
    }

    public boolean hasEnoughEssence() {
        ItemStack essence = items.get(ESSENCE_SLOT);
        return essence.is(ItemRegistry.ARCANE_ESSENCE.get()) && essence.getCount() >= getRequiredEssence();
    }

    void craft(Player player, ArcaneWorkbenchRecipe recipe) {
        NonNullList<ItemStack> remaining;
        ForgeHooks.setCraftingPlayer(player);
        try {
            remaining = recipe.getRemainingItems(this);
        } finally {
            ForgeHooks.setCraftingPlayer(null);
        }
        // Apply one whole craft before notifying menus, comparators or hoppers.
        shrink(ESSENCE_SLOT, getRequiredEssence());
        for (int slot = 0; slot < GRID_SIZE; slot++) {
            if (!items.get(slot).isEmpty()) shrink(slot, 1);
            if (slot < remaining.size() && !remaining.get(slot).isEmpty()) {
                returnContainer(player, slot, remaining.get(slot));
            }
        }
        setChanged();
    }

    private void shrink(int slot, int count) {
        ItemStack stack = items.get(slot);
        if (stack.getCount() <= count) items.set(slot, ItemStack.EMPTY);
        else stack.shrink(count);
    }

    private void returnContainer(Player player, int slot, ItemStack remainder) {
        ItemStack current = items.get(slot);
        if (current.isEmpty()) {
            items.set(slot, remainder);
            return;
        }
        if (ItemStack.isSameItemSameTags(current, remainder)) {
            int space = Math.min(current.getMaxStackSize(), getMaxStackSize()) - current.getCount();
            if (space > 0) {
                int merged = Math.min(space, remainder.getCount());
                current.grow(merged);
                remainder.shrink(merged);
            }
        }
        if (!remainder.isEmpty()) {
            player.getInventory().add(remainder);
            if (!remainder.isEmpty()) player.drop(remainder, false);
        }
    }

    @Override
    public int getContainerSize() {
        return TOTAL_SLOTS;
    }

    @Override
    public boolean isEmpty() {
        for (var stack : items) if (!stack.isEmpty()) return false;
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot >= 0 && slot < TOTAL_SLOTS ? items.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack removed = ContainerHelper.removeItem(items, slot, amount);
        if (!removed.isEmpty()) setChanged();
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack removed = ContainerHelper.takeItem(items, slot);
        if (!removed.isEmpty()) invalidateGrid();
        return removed;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot >= 0 && (slot < GRID_SIZE || slot == ESSENCE_SLOT && stack.is(ItemRegistry.ARCANE_ESSENCE.get()));
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= TOTAL_SLOTS) return;
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
        setChanged();
    }

    @Override
    public void setChanged() {
        // Slot merges can change the count in place without a setItem call.
        invalidateGrid();
        super.setChanged();
    }

    private void invalidateGrid() {
        occupied = -1;
        revision++;
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
        setChanged();
    }

    @Override
    protected Component getDefaultName() {
        return TITLE;
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        return new ArcaneWorkbenchMenu(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.clear();
        ContainerHelper.loadAllItems(tag, items);
        invalidateGrid();
    }
}
