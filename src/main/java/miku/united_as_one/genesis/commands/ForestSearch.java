package miku.united_as_one.genesis.commands;

import miku.united_as_one.genesis.content.worldgen.BiomeKeys;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import org.jetbrains.annotations.Nullable;

/**
 * Sample the same sea-level plane required by ForestLanding. Underground matches cannot
 * be landing sites. Only the biome source and noise sampler run on the generation executor.
 */
final class ForestSearch {
    private static final int HORIZONTAL_STEP = 32;

    private final BiomeSource biomes;
    private final Climate.Sampler sampler;
    private final BlockPos origin;
    private final int rings;
    private volatile boolean cancelled;

    ForestSearch(BiomeSource biomes, Climate.Sampler sampler, BlockPos origin, int radius) {
        this.biomes = biomes;
        this.sampler = sampler;
        this.origin = origin;
        this.rings = radius / HORIZONTAL_STEP;
    }

    void cancel() {
        cancelled = true;
    }

    @Nullable
    BlockPos find() {
        int qy = QuartPos.fromBlock(origin.getY());
        for (var cell : BlockPos.spiralAround(BlockPos.ZERO, rings, Direction.EAST, Direction.SOUTH)) {
            if (cancelled) return null;
            int x = origin.getX() + cell.getX() * HORIZONTAL_STEP;
            int z = origin.getZ() + cell.getZ() * HORIZONTAL_STEP;
            int qx = QuartPos.fromBlock(x);
            int qz = QuartPos.fromBlock(z);
            if (biomes.getNoiseBiome(qx, qy, qz, sampler).is(BiomeKeys.SOURCE_FOREST)) {
                return new BlockPos(x, origin.getY(), z);
            }
        }
        return null;
    }
}
