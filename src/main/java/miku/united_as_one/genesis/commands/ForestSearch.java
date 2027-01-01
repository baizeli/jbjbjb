package miku.united_as_one.genesis.commands;

import miku.united_as_one.genesis.content.worldgen.BiomeKeys;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import org.jetbrains.annotations.Nullable;

/** The same horizontal spiral and vertical samples as BiomeSource.findClosestBiome3d.
 * Only the generator's noise inputs are used on the world-generation executor. */
final class ForestSearch {
    private static final int HORIZONTAL_STEP = 32;
    private static final int VERTICAL_STEP = 64;

    private final BiomeSource biomes;
    private final Climate.Sampler sampler;
    private final BlockPos origin;
    private final int[] heights;
    private final int rings;
    private volatile boolean cancelled;

    ForestSearch(BiomeSource biomes, Climate.Sampler sampler, BlockPos origin, int radius, int minY, int maxY) {
        this.biomes = biomes;
        this.sampler = sampler;
        this.origin = origin;
        this.rings = radius / HORIZONTAL_STEP;
        heights = Mth.outFromOrigin(origin.getY(), minY + 1, maxY, VERTICAL_STEP).toArray();
    }

    void cancel() {
        cancelled = true;
    }

    @Nullable
    BlockPos find() {
        for (var cell : BlockPos.spiralAround(BlockPos.ZERO, rings, Direction.EAST, Direction.SOUTH)) {
            if (cancelled) return null;
            int x = origin.getX() + cell.getX() * HORIZONTAL_STEP;
            int z = origin.getZ() + cell.getZ() * HORIZONTAL_STEP;
            int qx = QuartPos.fromBlock(x);
            int qz = QuartPos.fromBlock(z);
            for (int y : heights) {
                if (biomes.getNoiseBiome(qx, QuartPos.fromBlock(y), qz, sampler).is(BiomeKeys.SOURCE_FOREST)) {
                    return new BlockPos(x, y, z);
                }
            }
        }
        return null;
    }
}
