package miku.united_as_one.genesis.content.block.cauldron;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IngredientAssignmentTest {
    @Test
    void everyFourByFourCompatibilityMatrixKeepsTheFirstFeasibleSlot() {
        int[] candidates = new int[4];
        for (int matrix = 0; matrix < 65536; matrix++) {
            for (int row = 0; row < 4; row++) candidates[row] = (matrix >>> (4 * row)) & 15;
            assertEquals(reference(candidates, 0, 0), IngredientAssignment.outputSlot(candidates));
        }
    }

    @Test
    void overlappingIngredientsAndNinthSlot() {
        assertEquals(8, IngredientAssignment.outputSlot(new int[]{511, 1, 2, 4, 8, 16, 32, 64, 128}));
        assertEquals(-1, IngredientAssignment.outputSlot(new int[]{255, 255, 255, 255, 255, 255, 255, 255, 255}));
        assertEquals(2, IngredientAssignment.outputSlot(new int[]{260, 256}));
    }

    private static int reference(int[] masks, int row, int used) {
        if (row == masks.length) return 0;
        for (int slot = 0; slot < masks.length; slot++) {
            int bit = 1 << slot;
            if ((used & bit) == 0 && (masks[row] & bit) != 0 && reference(masks, row + 1, used | bit) >= 0) {
                return slot;
            }
        }
        return -1;
    }
}
