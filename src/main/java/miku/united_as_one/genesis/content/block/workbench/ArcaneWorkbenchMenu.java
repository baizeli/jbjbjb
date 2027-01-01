package miku.united_as_one.genesis.content.block.workbench;

import io.redspace.ironsspellbooks.registries.ItemRegistry;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class ArcaneWorkbenchMenu extends AbstractContainerMenu {
    private static final int X_SHIFT = 31;
    private static final int Y_SHIFT = 27;
    public static final int RESULT_SLOT = 0;
    public static final int ESSENCE_MENU_SLOT = 1;
    public static final int GRID_START = 2;
    public static final int GRID_END_EXCLUSIVE = GRID_START + ArcaneWorkbenchBlockEntity.GRID_SIZE;
    public static final int INVENTORY_START = GRID_END_EXCLUSIVE;
    public static final int INVENTORY_END_EXCLUSIVE = INVENTORY_START + 27;
    public static final int HOTBAR_START = INVENTORY_END_EXCLUSIVE;
    public static final int HOTBAR_END_EXCLUSIVE = HOTBAR_START + 9;

    private final Container inputs;

    public ArcaneWorkbenchMenu(int id, Inventory inventory, ArcaneWorkbenchBlockEntity table) {
        this(MenuTypeRegistry.ARCANE_WORKBENCH.get(), id, inventory, table);
    }

    ArcaneWorkbenchMenu(MenuType<?> type, int id, Inventory inventory) {
        this(type, id, inventory, null);
    }

    private ArcaneWorkbenchMenu(MenuType<?> type, int id, Inventory inventory, @Nullable ArcaneWorkbenchBlockEntity table) {
        super(type, id);
        inputs = table == null ? new SimpleContainer(ArcaneWorkbenchBlockEntity.TOTAL_SLOTS) : table;
        int x = 131 + X_SHIFT;
        int y = 36 + Y_SHIFT;
        ResultContainer output = new ResultContainer();
        addSlot(table == null ? new Slot(output, 0, x, y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        } : new WorkbenchResultSlot(inventory.player, table, output, x, y));
        addSlot(new Slot(inputs, ArcaneWorkbenchBlockEntity.ESSENCE_SLOT, x, 70 + Y_SHIFT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ItemRegistry.ARCANE_ESSENCE.get());
            }
        });
        for (int row = 0; row < ArcaneWorkbenchBlockEntity.GRID_HEIGHT; row++) {
            for (int col = 0; col < ArcaneWorkbenchBlockEntity.GRID_WIDTH; col++) {
                int index = col + row * ArcaneWorkbenchBlockEntity.GRID_WIDTH;
                addSlot(new Slot(inputs, index, X_SHIFT + col * 18, Y_SHIFT + row * 18));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, X_SHIFT + col * 18, 103 + row * 18 + Y_SHIFT));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, X_SHIFT + col * 18, 161 + Y_SHIFT));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return inputs.stillValid(player);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.index != RESULT_SLOT && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        ItemStack stack = slot.getItem();
        if (stack.isEmpty() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        if (index == RESULT_SLOT && !fitsInventory(stack)) return ItemStack.EMPTY;

        ItemStack copy = stack.copy();
        if (index < INVENTORY_START) {
            if (!moveItemStackTo(stack, INVENTORY_START, HOTBAR_END_EXCLUSIVE, true)) return ItemStack.EMPTY;
            if (index == RESULT_SLOT) slot.onQuickCraft(stack, copy);
        } else {
            boolean placed = stack.is(ItemRegistry.ARCANE_ESSENCE.get())
                    && moveItemStackTo(stack, ESSENCE_MENU_SLOT, ESSENCE_MENU_SLOT + 1, false);
            if (!placed && !moveItemStackTo(stack, GRID_START, GRID_END_EXCLUSIVE, false)) return ItemStack.EMPTY;
        }
        if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return copy;
    }

    private boolean fitsInventory(ItemStack result) {
        int needed = result.getCount();
        for (int i = HOTBAR_END_EXCLUSIVE - 1; i >= INVENTORY_START; i--) {
            Slot target = slots.get(i);
            ItemStack current = target.getItem();
            if (current.isEmpty()) {
                if (target.mayPlace(result)) needed -= target.getMaxStackSize(result);
            } else if (result.isStackable() && ItemStack.isSameItemSameTags(current, result)) {
                needed -= Math.max(0, target.getMaxStackSize(result) - current.getCount());
            }
            if (needed <= 0) return true;
        }
        return false;
    }
}
