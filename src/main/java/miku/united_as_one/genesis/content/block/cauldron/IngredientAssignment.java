package miku.united_as_one.genesis.content.block.cauldron;

/**
 * Bipartite matching between ingredients and occupied slots. A slot can move to a different
 * compatible ingredient along an augmenting path, without retrying whole permutations.
 */
final class IngredientAssignment {
    private final int[] candidates;
    private final int[] owner = new int[9];
    private int visited;

    private IngredientAssignment(int[] candidates) {
        this.candidates = candidates;
    }

    static int outputSlot(int[] candidates) {
        var assignment = new IngredientAssignment(candidates);
        // Resolve ingredient zero last so it keeps the first feasible output slot in inventory order.
        for (int i = candidates.length - 1; i >= 0; i--) {
            assignment.visited = 0;
            int slot = assignment.place(i);
            if (slot < 0 || i == 0) return slot;
        }
        return -1;
    }

    private int place(int ingredient) {
        int mask = candidates[ingredient];
        while ((mask & ~visited) != 0) {
            int slot = Integer.numberOfTrailingZeros(mask & ~visited);
            visited |= 1 << slot;
            if (owner[slot] == 0 || place(owner[slot] - 1) >= 0) {
                owner[slot] = ingredient + 1;
                return slot;
            }
        }
        return -1;
    }
}
