package miku.united_as_one.genesis.content.block.workbench;

import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;

import static miku.united_as_one.genesis.content.block.workbench.ArcaneWorkbenchBlockEntity.GRID_WIDTH;

/** A bit per grid cell. A trimmed pattern has only one possible offset in an occupied grid. */
final class WorkbenchPattern {
    private static final int COLUMN_MASK = (1 << GRID_WIDTH) - 1;
    private final int width;
    private final List<Ingredient> ingredients;
    private final int forward;
    private final int reversed;

    WorkbenchPattern(int width, List<Ingredient> ingredients) {
        this.width = width;
        this.ingredients = ingredients;
        int normal = 0, mirrored = 0;
        for (int i = 0; i < ingredients.size(); i++) {
            if (ingredients.get(i).isEmpty()) continue;
            int row = i / width * GRID_WIDTH;
            int col = i % width;
            normal |= 1 << (row + col);
            mirrored |= 1 << (row + width - col - 1);
        }
        if (normal == 0) throw new IllegalArgumentException("Empty workbench pattern");
        forward = normal;
        reversed = mirrored;
    }

    static int scan(CraftingContainer grid) {
        int mask = 0, index = 0;
        for (int y = 0; y < grid.getHeight(); y++) {
            for (int x = 0; x < grid.getWidth(); x++) {
                if (!grid.getItem(index++).isEmpty()) mask |= 1 << (x + y * GRID_WIDTH);
            }
        }
        return mask;
    }

    int size() {
        return Integer.bitCount(forward);
    }

    boolean matches(CraftingContainer grid) {
        int occupied = grid instanceof ArcaneWorkbenchBlockEntity table ? table.occupied() : scan(grid);
        if (occupied == 0) return false;
        int top = Integer.numberOfTrailingZeros(occupied) / GRID_WIDTH;
        int columns = 0;
        for (int row = occupied; row != 0; row >>>= GRID_WIDTH) columns |= row;
        int left = Integer.numberOfTrailingZeros(columns & COLUMN_MASK);
        int normalized = occupied >>> (top * GRID_WIDTH + left);
        int first = top * grid.getWidth() + left;
        return normalized == forward && test(grid, first, normalized, false)
                || normalized == reversed && test(grid, first, normalized, true);
    }

    private boolean test(CraftingContainer grid, int first, int mask, boolean mirror) {
        while (mask != 0) {
            int bit = Integer.numberOfTrailingZeros(mask);
            int x = bit % GRID_WIDTH, y = bit / GRID_WIDTH;
            Ingredient ingredient = ingredients.get(y * width + (mirror ? width - 1 - x : x));
            if (!ingredient.test(grid.getItem(first + y * grid.getWidth() + x))) return false;
            mask &= mask - 1;
        }
        return true;
    }
}
