package miku.united_as_one.genesis.content.worldgen.tree;

import com.mojang.serialization.Codec;
import miku.united_as_one.genesis.content.block.BlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public final class QuietnessHorrorTreeFeature extends Feature<NoneFeatureConfiguration> {
    public QuietnessHorrorTreeFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var origin = context.origin();
        var cursor = new BlockPos.MutableBlockPos();
        if (!validGround(level.getBlockState(cursor.setWithOffset(origin, 0, -1, 0)))) return false;

        int height = 4 + context.random().nextInt(3);
        if (!TreePlacement.fits(level, origin, height) || !hasFooting(level, origin, cursor)
                || !TreePlacement.clearTrunk(level, origin, height - 2, cursor)
                || !clearCanopy(level, origin, height, cursor)) return false;

        var grass = BlockRegistry.QUIETNESS_GRASS.getDefaultState();
        var log = BlockRegistry.QUIETNESS_LOG.getDefaultState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        level.setBlock(cursor.setWithOffset(origin, 0, -1, 0), grass, Block.UPDATE_CLIENTS);
        for (int y = 0; y < height; y++) {
            level.setBlock(cursor.setWithOffset(origin, 0, y, 0), log, Block.UPDATE_CLIENTS);
        }
        var leaf = BlockRegistry.QUIETNESS_PLANKS.leaves().getDefaultState().setValue(LeavesBlock.PERSISTENT, false);
        for (int y = height - 2; y <= height; y++) {
            int radius = y == height ? 1 : 2;
            var state = leaf.setValue(LeavesBlock.DISTANCE, Math.max(1, height - y));
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx == 0 && dz == 0 && y < height) continue;
                    if (Math.abs(dx) == radius && Math.abs(dz) == radius && y != height - 1) continue;
                    level.setBlock(cursor.setWithOffset(origin, dx, y, dz), state, Block.UPDATE_CLIENTS);
                }
            }
        }
        level.setBlock(cursor.setWithOffset(origin, 0, height + 1, 0),
                leaf.setValue(LeavesBlock.DISTANCE, 1), Block.UPDATE_CLIENTS);
        return true;
    }

    private static boolean clearCanopy(WorldGenLevel level, BlockPos origin, int height, BlockPos.MutableBlockPos cursor) {
        for (int y = height - 2; y <= height + 1; y++) {
            int radius = y >= height ? 1 : 2;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (!TreePlacement.canReplace(level.getBlockState(cursor.setWithOffset(origin, dx, y, dz)))) return false;
                }
            }
        }
        return true;
    }

    private static boolean hasFooting(WorldGenLevel level, BlockPos origin, BlockPos.MutableBlockPos cursor) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!validGround(level.getBlockState(cursor.setWithOffset(origin, dx, -1, dz)))
                        || !level.isEmptyBlock(cursor.setWithOffset(origin, dx, 0, dz))) return false;
            }
        }
        return true;
    }

    private static boolean validGround(BlockState state) {
        return state.is(Blocks.NETHERRACK) || state.is(Blocks.WARPED_NYLIUM) || state.is(Blocks.CRIMSON_NYLIUM)
                || state.is(BlockRegistry.GENESIS_DIRT.get()) || state.is(BlockRegistry.QUIETNESS_GRASS.get());
    }
}
