package miku.united_as_one.genesis.gametest.worldgen;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.worldgen.BiomeKeys;
import miku.united_as_one.genesis.content.worldgen.FeatureRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WorldGenerationGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void biomesAndOrePlacement(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var biomes = registries.registryOrThrow(Registries.BIOME);
        var source = biomes.getHolderOrThrow(BiomeKeys.SOURCE_FOREST);
        var horror = biomes.getHolderOrThrow(BiomeKeys.HORROR_FOREST);
        helper.assertTrue(source.is(BiomeTags.IS_OVERWORLD) && horror.is(BiomeTags.IS_NETHER), "forest dimensions");
        checkFeatures(helper, source.value(), "source_forest_terrain", "source_tree", "source_big_tree", "source_tall_tree",
                "source_pool", "source_forest_rock", "ore_arcane_crystal", "ore_arcane_crystal_large", "ore_arcane_crystal_buried");
        checkFeatures(helper, horror.value(), "quietness_horror_tree", "ore_divine_metal");
        checkFeatures(helper, biomes.getOrThrow(Biomes.END_HIGHLANDS), "ore_violet_galaxy");
        checkOre(helper, "arcane_crystal_small", 4, 0.5F);
        checkOre(helper, "arcane_crystal_large", 12, 0.7F);
        checkOre(helper, "arcane_crystal_buried", 8, 1);
        checkOre(helper, "divine_metal", 3, 1);
        checkOre(helper, "violet_galaxy", 3, 1);
        helper.succeed();
    }

    private static void checkFeatures(GameTestHelper helper, Biome biome, String... names) {
        var placed = helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        for (var name : names) {
            var expected = placed.get(Genesis.id(name));
            long count = biome.getGenerationSettings().features().stream()
                    .flatMap(step -> step.stream()).filter(holder -> holder.value() == expected).count();
            helper.assertTrue(count == 1, "one placement of " + name + ", got " + count);
        }
    }

    private static void checkOre(GameTestHelper helper, String name, int size, float discard) {
        var registry = helper.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        var feature = registry.get(Genesis.id("ore_" + name));
        helper.assertTrue(feature != null && feature.config() instanceof OreConfiguration ore
                && ore.size == size && ore.discardChanceOnAirExposure == discard, "vein parameters " + name);
    }

    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void towerAndBlockedSapling(GameTestHelper helper) {
        var level = helper.getLevel();
        var registries = level.registryAccess();
        var id = Genesis.id("desert_tower");
        var set = registries.registryOrThrow(Registries.STRUCTURE_SET).get(id);
        var structure = registries.registryOrThrow(Registries.STRUCTURE).get(id);
        helper.assertTrue(set.placement() instanceof RandomSpreadStructurePlacement placement
                && placement.spacing() == 32 && placement.separation() == 12
                && set.structures().size() == 1 && set.structures().get(0).structure().value() == structure,
                "tower placement and structure");
        helper.assertTrue(level.getServer().getStructureManager().get(id).isPresent()
                && registries.registryOrThrow(Registries.TEMPLATE_POOL).get(id) != null, "tower template and pool");

        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(pos.below(), Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(pos.above(), Blocks.STONE.defaultBlockState());
        var tree = registries.registryOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(FeatureRegistry.SOURCE_TREE);
        boolean placed = tree.place(level, level.getChunkSource().getGenerator(), RandomSource.create(42), pos);
        helper.assertTrue(!placed && level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK)
                && level.getBlockState(pos.above()).is(Blocks.STONE), "blocked tree leaves soil and obstacle intact");
        helper.succeed();
    }
}
