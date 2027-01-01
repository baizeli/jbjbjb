package miku.united_as_one.genesis.content.worldgen;

import com.mojang.serialization.Codec;
import miku.united_as_one.genesis.content.block.BlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public final class SourceForestTerrainFeature extends Feature<NoneFeatureConfiguration> {
    private static final int SOIL_DEPTH = 3;
    private static final int STONE_DEPTH = 8;
    private static final int MAX_DROP = 10;
    private static final Direction[] SIDES = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
    private static final int RADIUS = 2;
    private static final int WIDTH = 16 + RADIUS * 2;

    public SourceForestTerrainFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        return new Surface(context.level(), context.origin()).replace();
    }

    /** Owned by one decoration pass. Replacing solid terrain never changes WORLD_SURFACE_WG. */
    private static final class Surface {
        private final WorldGenLevel level;
        private final int startX, startZ, minY, sea;
        private final int[] heights = new int[WIDTH * WIDTH];
        private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        private final BlockState grass = BlockRegistry.SOURCE_GRASS.getDefaultState();
        private final BlockState sand = BlockRegistry.SOURCE_SAND.getDefaultState();
        private final BlockState dirt = BlockRegistry.SOURCE_DIRT.getDefaultState();
        private final BlockState stone = BlockRegistry.SOURCE_STONE.getDefaultState();

        Surface(WorldGenLevel level, BlockPos origin) {
            this.level = level;
            startX = origin.getX() & ~15;
            startZ = origin.getZ() & ~15;
            minY = level.getMinBuildHeight();
            sea = level.getSeaLevel();
        }

        boolean replace() {
            int floor = Math.max(0, minY);
            boolean changed = false;
            for (int x = startX; x < startX + 16; x++) {
                for (int z = startZ; z < startZ + 16; z++) {
                    int top = height(x, z) - 1;
                    if (top < minY || !level.getBiome(cursor.set(x, top, z)).is(BiomeKeys.SOURCE_FOREST)) continue;
                    int y = top;
                    // Below zero the original cave guard always rejected this column.
                    while (y >= floor && !natural(level.getBlockState(cursor.set(x, y, z)))) y--;
                    if (y < floor) continue;
                    boolean submerged = !level.getFluidState(cursor.set(x, y + 1, z)).isEmpty();
                    if ((!submerged && y < sea - MAX_DROP) || belowCliff(x, y, z)) continue;
                    changed |= paint(x, y, z, surfaceBlock(x, y, z, submerged));
                }
            }
            return changed;
        }

        private int height(int x, int z) {
            int index = (x - startX + RADIUS) * WIDTH + z - startZ + RADIUS;
            int cached = heights[index];
            if (cached != 0) return cached + minY - 1;
            int value = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            heights[index] = value - minY + 1;
            return value;
        }

        private boolean belowCliff(int x, int y, int z) {
            for (int dx = -RADIUS; dx <= RADIUS; dx++) {
                int range = RADIUS - Math.abs(dx);
                for (int dz = -range; dz <= range; dz++) {
                    if ((dx != 0 || dz != 0) && height(x + dx, z + dz) - 1 > y + MAX_DROP) return true;
                }
            }
            return false;
        }

        private BlockState surfaceBlock(int x, int y, int z, boolean submerged) {
            if (y < sea - 3 || y > sea + 1) return submerged ? stone : grass;
            if (submerged) return sand;
            for (var side : SIDES) {
                for (int depth = y; depth <= sea; depth++) {
                    cursor.set(x + side.getStepX(), depth, z + side.getStepZ());
                    if (!level.getFluidState(cursor).isEmpty()) return sand;
                }
            }
            return grass;
        }

        private boolean paint(int x, int top, int z, BlockState surface) {
            boolean changed = false;
            int bottom = Math.max(minY, top - STONE_DEPTH);
            for (int y = top; y >= bottom; y--) {
                BlockState current = level.getBlockState(cursor.set(x, y, z));
                if (current.is(Blocks.DEEPSLATE) || current.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES)
                        || (y != top && !natural(current))) continue;
                BlockState next = y == top ? surface : top - y <= SOIL_DEPTH ? dirt : stone;
                if (!current.is(next.getBlock())) {
                    level.setBlock(cursor, next, Block.UPDATE_CLIENTS);
                    changed = true;
                }
            }
            return changed;
        }

        private boolean natural(BlockState state) {
            if (state.isAir() || !state.getFluidState().isEmpty()) return false;
            Block block = state.getBlock();
            return block == grass.getBlock() || block == dirt.getBlock() || block == sand.getBlock() || block == stone.getBlock()
                    || block == Blocks.GRAVEL || block == Blocks.SANDSTONE || block == Blocks.RED_SANDSTONE || block == Blocks.CLAY
                    || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.STONE_ORE_REPLACEABLES)
                    || state.is(BlockTags.DIRT) || state.is(BlockTags.SAND);
        }
    }
}
