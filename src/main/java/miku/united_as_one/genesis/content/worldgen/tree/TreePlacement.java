package miku.united_as_one.genesis.content.worldgen.tree;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;

final class TreePlacement {
    private TreePlacement() {
    }

    static boolean fits(WorldGenLevel level, BlockPos origin, int height) {
        return origin.getY() > level.getMinBuildHeight() && origin.getY() + height + 2 < level.getMaxBuildHeight();
    }

    static boolean clearTrunk(WorldGenLevel level, BlockPos origin, int height, BlockPos.MutableBlockPos cursor) {
        for (int y = 0; y < height; y++) {
            if (!canReplace(level.getBlockState(cursor.setWithOffset(origin, 0, y, 0)))) return false;
        }
        return true;
    }

    static boolean canReplace(BlockState state) {
        return state.isAir() || state.is(BlockTags.REPLACEABLE_BY_TREES) || state.is(BlockTags.LEAVES);
    }
}
