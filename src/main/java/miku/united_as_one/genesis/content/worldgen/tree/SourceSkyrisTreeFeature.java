package miku.united_as_one.genesis.content.worldgen.tree;

import com.mojang.serialization.Codec;
import miku.united_as_one.genesis.content.block.BlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.HashSet;
import java.util.Set;

public final class SourceSkyrisTreeFeature extends Feature<NoneFeatureConfiguration> {
    public SourceSkyrisTreeFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        BlockPos ground = origin.below();
        BlockState soil = level.getBlockState(ground);
        if (!soil.is(BlockTags.DIRT) && !soil.is(BlockRegistry.SOURCE_DIRT.get())
                && !soil.is(BlockRegistry.SOURCE_GRASS.get())) return false;

        int height = 10 + random.nextInt(5);
        if (!TreePlacement.fits(level, origin, height)
                || !TreePlacement.clearTrunk(level, origin, height, new BlockPos.MutableBlockPos())) return false;

        Set<BlockPos> logs = new HashSet<>();
        BlockState trunk = BlockRegistry.SOURCE_LOG.getDefaultState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        level.setBlock(ground, BlockRegistry.SOURCE_DIRT.getDefaultState(), Block.UPDATE_CLIENTS);
        for (int y = 0; y < height; y++) {
            var pos = origin.above(y).immutable();
            level.setBlock(pos, trunk, Block.UPDATE_CLIENTS);
            logs.add(pos);
        }

        var canopy = new SourceCanopy(origin, height);
        canopy.disk(origin.above(height - 5), 4, 1, random);
        canopy.disk(origin.above(height - 4), 5, 0, random);
        canopy.disk(origin.above(height - 3), 4, 1, random);
        canopy.disk(origin.above(height - 1), 3, 1, random);
        canopy.disk(origin.above(height), 2, 1, random);
        canopy.top(origin.above(height + 1));

        var directions = shuffledDirections(random);
        int count = 3 + random.nextInt(2);
        for (int i = 0; i < count; i++) {
            Direction direction = directions[i];
            int y = height - 6 + random.nextInt(4);
            int length = 2 + random.nextInt(3);
            var tip = branch(level, logs, origin.above(y), direction, length);
            canopy.disk(tip, 3, 1, random);
            canopy.disk(tip.above(), 2, 1, random);
        }
        canopy.place(level, logs, random);
        return true;
    }

    private static BlockPos branch(WorldGenLevel level, Set<BlockPos> logs, BlockPos tip, Direction direction, int length) {
        BlockState log = BlockRegistry.SOURCE_LOG.getDefaultState().setValue(RotatedPillarBlock.AXIS, direction.getAxis());
        for (int step = 0; step < length; step++) {
            BlockPos next = tip.relative(direction);
            if (!TreePlacement.canReplace(level.getBlockState(next))) break;
            level.setBlock(next, log, Block.UPDATE_CLIENTS);
            logs.add(next);
            tip = next;
        }
        return tip;
    }

    private static Direction[] shuffledDirections(RandomSource random) {
        Direction[] directions = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
        for (int i = directions.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            Direction swap = directions[i];
            directions[i] = directions[j];
            directions[j] = swap;
        }
        return directions;
    }
}
