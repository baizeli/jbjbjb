package miku.united_as_one.genesis.commands;

import miku.united_as_one.genesis.content.block.BlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.function.Predicate;

/** Read only fully available chunks. The horizontal window is square, the ranking is Euclidean in 3D. */
public final class LoadedOreSearch {
    static final int MAX_RADIUS = 256;

    public enum Target implements Predicate<BlockState> {
        ARCANE("arcane", -64, 16, BlockRegistry.ARCANE_CRYSTAL_ORE.get(), BlockRegistry.ARCANE_CRYSTAL_ORE_DEEPSLATE.get()),
        DIVINE("divine", 8, 33, BlockRegistry.DIVINE_METAL_ORE.get()),
        VIOLET("violet", 30, 80, BlockRegistry.VIOLET_GALAXY_ORE.get()),
        ALL("all", Integer.MIN_VALUE, Integer.MAX_VALUE, BlockRegistry.ARCANE_CRYSTAL_ORE.get(),
                BlockRegistry.ARCANE_CRYSTAL_ORE_DEEPSLATE.get(), BlockRegistry.DIVINE_METAL_ORE.get(),
                BlockRegistry.VIOLET_GALAXY_ORE.get());

        final String argument;
        private final int minY;
        private final int maxY;
        private final Set<Block> blocks;

        Target(String argument, int minY, int maxY, Block... blocks) {
            this.argument = argument;
            this.minY = minY;
            this.maxY = maxY;
            this.blocks = Set.of(blocks);
        }

        @Override
        public boolean test(BlockState state) {
            return blocks.contains(state.getBlock());
        }
    }

    public record Result(BlockPos pos, Block block, long distanceSquared) {
    }

    private final BlockPos origin;
    private final Target target;
    private final int radius;
    private final int minY;
    private final int maxY;
    private Block best;
    private long distance = Long.MAX_VALUE;
    private int bestX, bestY, bestZ;

    private LoadedOreSearch(ServerLevel level, BlockPos origin, Target target, int radius) {
        this.origin = origin;
        this.target = target;
        this.radius = radius;
        minY = Math.max(level.getMinBuildHeight(), target.minY);
        maxY = Math.min(level.getMaxBuildHeight() - 1, target.maxY);
    }

    @Nullable
    public static Result find(ServerLevel level, BlockPos origin, Target target, int radius) {
        if (radius < 0 || radius > MAX_RADIUS) throw new IllegalArgumentException("Invalid search radius " + radius);
        var search = new LoadedOreSearch(level, origin, target, radius);
        if (search.minY > search.maxY) return null;
        int rings = (radius + 15) >> 4;
        for (var offset : BlockPos.spiralAround(BlockPos.ZERO, rings, Direction.EAST, Direction.SOUTH)) {
            int chunkX = (origin.getX() >> 4) + offset.getX();
            int chunkZ = (origin.getZ() >> 4) + offset.getZ();
            search.visit(level, chunkX, chunkZ);
            if (search.distance == 0) break;
        }
        if (search.best == null) return null;
        return new Result(new BlockPos(search.bestX, search.bestY, search.bestZ), search.best, search.distance);
    }

    private void visit(ServerLevel level, int chunkX, int chunkZ) {
        int x0 = Math.max(chunkX << 4, origin.getX() - radius);
        int x1 = Math.min((chunkX << 4) + 15, origin.getX() + radius);
        int z0 = Math.max(chunkZ << 4, origin.getZ() - radius);
        int z1 = Math.min((chunkZ << 4) + 15, origin.getZ() + radius);
        if (x0 > x1 || z0 > z1) return;
        long horizontal = gapSquared(origin.getX(), x0, x1) + gapSquared(origin.getZ(), z0, z1);
        if (horizontal > distance) return;

        LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
        if (chunk == null) return;
        for (int sectionY = minY >> 4; sectionY <= maxY >> 4; sectionY++) {
            int y0 = Math.max(minY, sectionY << 4);
            int y1 = Math.min(maxY, (sectionY << 4) + 15);
            if (horizontal + gapSquared(origin.getY(), y0, y1) > distance) continue;
            var section = chunk.getSection(chunk.getSectionIndexFromSectionY(sectionY));
            if (section.hasOnlyAir() || !section.maybeHas(target)) continue;
            scan(section, x0, x1, y0, y1, z0, z1);
        }
    }

    private void scan(LevelChunkSection section, int x0, int x1, int y0, int y1, int z0, int z1) {
        // Walk palette storage in its native order. Reproduce the previous x, z, y tie-break explicitly.
        for (int y = y0; y <= y1; y++) {
            long dy = square(y - origin.getY());
            if (dy > distance) continue;
            for (int z = z0; z <= z1; z++) {
                long yz = dy + square(z - origin.getZ());
                if (yz > distance) continue;
                for (int x = x0; x <= x1; x++) {
                    BlockState state = section.getBlockState(x & 15, y & 15, z & 15);
                    if (!target.test(state)) continue;
                    long d = yz + square(x - origin.getX());
                    if (d < distance || d == distance && earlier(x, y, z)) {
                        distance = d;
                        best = state.getBlock();
                        bestX = x;
                        bestY = y;
                        bestZ = z;
                    }
                }
            }
        }
    }

    private boolean earlier(int x, int y, int z) {
        if (x != bestX) return x < bestX;
        if (z != bestZ) return z < bestZ;
        return y < bestY;
    }

    private static long gapSquared(int center, int min, int max) {
        if (center < min) return square(min - center);
        if (center > max) return square(center - max);
        return 0;
    }

    private static long square(long delta) {
        return delta * delta;
    }
}
