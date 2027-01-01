package miku.united_as_one.genesis.content.worldgen.tree;

import miku.united_as_one.genesis.content.block.BlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** A single tree's leaf candidates. The longest branch is four blocks, its disk extends three more. */
final class SourceCanopy {
    private static final int RADIUS = 4 + 3;
    private static final int CENTER = RADIUS + 1;
    private static final int SIDE = 2 * CENTER + 1;
    private static final int PLANE = SIDE * SIDE;
    // Same traversal order as Direction.values(), with a one-cell empty border.
    private static final int[] NEIGHBORS = {-PLANE, PLANE, -SIDE, SIDE, -1, 1};
    private static final byte CANDIDATE = -1;
    private static final byte LOG = -2;
    private static final int MAX_DISTANCE = 6;

    private final int minX, minY, minZ;
    private final byte[] cells;
    private int candidates;

    SourceCanopy(BlockPos origin, int height) {
        minX = origin.getX() - CENTER;
        minY = origin.getY() - 1;
        minZ = origin.getZ() - CENTER;
        cells = new byte[(height + 4) * PLANE];
    }

    private int index(BlockPos pos) {
        return (pos.getY() - minY) * PLANE + (pos.getZ() - minZ) * SIDE + pos.getX() - minX;
    }

    private void unpack(int index, BlockPos.MutableBlockPos cursor) {
        cursor.set(minX + index % SIDE, minY + index / PLANE, minZ + index / SIDE % SIDE);
    }

    void disk(BlockPos center, int radius, int allowance, RandomSource random) {
        int base = index(center);
        int square = radius * radius;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                int distance = x * x + z * z;
                if (distance > square + allowance) continue;
                if (distance > square - radius && random.nextInt(4) == 0) continue;
                add(base + x + z * SIDE);
            }
        }
    }

    void top(BlockPos pos) {
        add(index(pos));
    }

    private void add(int cell) {
        if (cells[cell] == 0) {
            cells[cell] = CANDIDATE;
            candidates++;
        }
    }

    void place(WorldGenLevel level, Set<BlockPos> logs, RandomSource random) {
        short[] queue = new short[candidates + logs.size()];
        int size = 0;
        for (var log : logs) {
            int cell = index(log);
            cells[cell] = LOG;
            queue[size++] = (short) cell;
        }
        var cursor = new BlockPos.MutableBlockPos();
        BlockState leaf = BlockRegistry.SOURCE_PLANKS.leaves().getDefaultState().setValue(LeavesBlock.PERSISTENT, false);
        int previous = 0;
        boolean placed = false;
        for (int head = 0; head < size; head++) {
            int cell = queue[head];
            int distance = cells[cell] == LOG ? 0 : cells[cell];
            if (distance < MAX_DISTANCE) {
                for (int step : NEIGHBORS) {
                    int next = cell + step;
                    if (cells[next] != CANDIDATE) continue;
                    cells[next] = (byte) (distance + 1);
                    queue[size++] = (short) next;
                }
            }
            if (distance == 0) continue;
            unpack(cell, cursor);
            if (!TreePlacement.canReplace(level.getBlockState(cursor))) {
                cells[cell] = 0;
                continue;
            }
            // Breadth-first order groups leaves of the same distance.
            if (previous != distance) {
                leaf = leaf.setValue(LeavesBlock.DISTANCE, distance);
                previous = distance;
            }
            level.setBlock(cursor, leaf, Block.UPDATE_CLIENTS);
            placed = true;
        }
        if (placed && random.nextFloat() <= 0.12F) placeCrystal(level, random, queue, size, cursor);
    }

    private void placeCrystal(WorldGenLevel level, RandomSource random, short[] queue, int size,
                              BlockPos.MutableBlockPos cursor) {
        // The old seed selects an index in stable distance order, breaking ties in HashMap order.
        // Rebuild that order only for trees that pass the crystal roll, including logs and blocked cells.
        Map<BlockPos, Byte> order = new HashMap<>();
        for (int i = 0; i < size; i++) {
            int cell = queue[i];
            unpack(cell, cursor);
            order.put(cursor.immutable(), cells[cell]);
        }
        var leaves = order.entrySet().stream()
                .filter(entry -> entry.getValue() > 0)
                .sorted(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .toList();
        for (int attempt = 0; attempt < 12; attempt++) {
            var below = leaves.get(random.nextInt(leaves.size())).below();
            if (level.isEmptyBlock(below)) {
                level.setBlock(below, BlockRegistry.SOURCE_CRYSTAL_BLOCK.getDefaultState(), Block.UPDATE_CLIENTS);
                return;
            }
        }
    }
}
