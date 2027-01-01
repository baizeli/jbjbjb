package miku.united_as_one.genesis.data.datagen.worldgen;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.block.BlockRegistry;
import miku.united_as_one.genesis.content.fluid.FluidRegistry;
import miku.united_as_one.genesis.content.worldgen.FeatureRegistry;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstapContext;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.LakeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.BlockPredicateFilter;
import net.minecraft.world.level.levelgen.placement.CountOnEveryLayerPlacement;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.minecraft.world.level.levelgen.placement.SurfaceWaterDepthFilter;

import java.util.List;

final class ForestFeatures {
    private static final ResourceKey<ConfiguredFeature<?, ?>> SOURCE_TREE = FeatureRegistry.SOURCE_TREE;
    private static final ResourceKey<ConfiguredFeature<?, ?>> SOURCE_BIG_TREE = configuredFeature("source_big_tree");
    private static final ResourceKey<ConfiguredFeature<?, ?>> SOURCE_TALL_TREE = configuredFeature("source_tall_tree");
    private static final ResourceKey<ConfiguredFeature<?, ?>> SOURCE_FOREST_ROCK = configuredFeature("source_forest_rock");
    private static final ResourceKey<ConfiguredFeature<?, ?>> SOURCE_POOL = configuredFeature("source_pool");
    private static final ResourceKey<ConfiguredFeature<?, ?>> SOURCE_FOREST_TERRAIN = configuredFeature("source_forest_terrain");
    private static final ResourceKey<ConfiguredFeature<?, ?>> QUIETNESS_HORROR_TREE = configuredFeature("quietness_horror_tree");
    static final ResourceKey<PlacedFeature> SOURCE_TREE_PLACED = placedFeature("source_tree");
    static final ResourceKey<PlacedFeature> SOURCE_BIG_TREE_PLACED = placedFeature("source_big_tree");
    static final ResourceKey<PlacedFeature> SOURCE_TALL_TREE_PLACED = placedFeature("source_tall_tree");
    static final ResourceKey<PlacedFeature> SOURCE_FOREST_ROCK_PLACED = placedFeature("source_forest_rock");
    static final ResourceKey<PlacedFeature> SOURCE_POOL_PLACED = placedFeature("source_pool");
    static final ResourceKey<PlacedFeature> SOURCE_FOREST_TERRAIN_PLACED = placedFeature("source_forest_terrain");
    static final ResourceKey<PlacedFeature> QUIETNESS_HORROR_TREE_PLACED = placedFeature("quietness_horror_tree");
    private ForestFeatures() {
    }

    static void configure(BootstapContext<ConfiguredFeature<?, ?>> context) {
        var sourceFluid = FluidRegistry.SOURCE_FLUID.getSource().defaultFluidState().createLegacyBlock();
        context.register(SOURCE_FOREST_TERRAIN, new ConfiguredFeature<>(
                FeatureRegistry.SOURCE_FOREST_TERRAIN.get(), NoneFeatureConfiguration.INSTANCE));
        for (var key : List.of(SOURCE_TREE, SOURCE_BIG_TREE, SOURCE_TALL_TREE)) {
            context.register(key, new ConfiguredFeature<>(FeatureRegistry.SOURCE_SKYRIS_TREE.get(), NoneFeatureConfiguration.INSTANCE));
        }
        context.register(SOURCE_FOREST_ROCK, new ConfiguredFeature<>(Feature.FOREST_ROCK,
                new BlockStateConfiguration(BlockRegistry.SOURCE_STONE.getDefaultState())));
        context.register(SOURCE_POOL, new ConfiguredFeature<>(Feature.LAKE, new LakeFeature.Configuration(
                BlockStateProvider.simple(sourceFluid), BlockStateProvider.simple(BlockRegistry.SOURCE_STONE.get()))));
        context.register(QUIETNESS_HORROR_TREE, new ConfiguredFeature<>(
                FeatureRegistry.QUIETNESS_HORROR_TREE.get(), NoneFeatureConfiguration.INSTANCE));
    }

    static void place(BootstapContext<PlacedFeature> context) {
        var features = context.lookup(Registries.CONFIGURED_FEATURE);
        var ground = BlockPredicateFilter.forPredicate(sourceForestTreeGround());
        context.register(SOURCE_FOREST_TERRAIN_PLACED, new PlacedFeature(features.getOrThrow(SOURCE_FOREST_TERRAIN), List.of()));
        context.register(SOURCE_TREE_PLACED, tree(features.getOrThrow(SOURCE_TREE), CountPlacement.of(1), ground));
        context.register(SOURCE_BIG_TREE_PLACED, tree(features.getOrThrow(SOURCE_BIG_TREE), RarityFilter.onAverageOnceEvery(8), ground));
        context.register(SOURCE_TALL_TREE_PLACED, tree(features.getOrThrow(SOURCE_TALL_TREE), RarityFilter.onAverageOnceEvery(5), ground));
        context.register(SOURCE_FOREST_ROCK_PLACED, surface(features.getOrThrow(SOURCE_FOREST_ROCK), 4));
        context.register(SOURCE_POOL_PLACED, surface(features.getOrThrow(SOURCE_POOL), 8));
        context.register(QUIETNESS_HORROR_TREE_PLACED, new PlacedFeature(features.getOrThrow(QUIETNESS_HORROR_TREE),
                List.of(CountOnEveryLayerPlacement.of(3), BiomeFilter.biome())));
    }

    private static PlacedFeature tree(Holder<ConfiguredFeature<?, ?>> tree, PlacementModifier count, BlockPredicateFilter ground) {
        return new PlacedFeature(tree, List.of(count, InSquarePlacement.spread(), SurfaceWaterDepthFilter.forMaxDepth(0),
                PlacementUtils.HEIGHTMAP_OCEAN_FLOOR, ground, BiomeFilter.biome()));
    }

    private static PlacedFeature surface(Holder<ConfiguredFeature<?, ?>> feature, int chance) {
        return new PlacedFeature(feature, List.of(RarityFilter.onAverageOnceEvery(chance), InSquarePlacement.spread(),
                PlacementUtils.HEIGHTMAP_WORLD_SURFACE, BiomeFilter.biome()));
    }

    private static BlockPredicate sourceForestTreeGround() {
        return BlockPredicate.matchesBlocks(
                Direction.DOWN.getNormal(),
                Blocks.GRASS_BLOCK,
                Blocks.DIRT,
                Blocks.COARSE_DIRT,
                Blocks.PODZOL,
                Blocks.ROOTED_DIRT,
                BlockRegistry.SOURCE_GRASS.get(),
                BlockRegistry.SOURCE_DIRT.get()
        );
    }

    private static ResourceKey<ConfiguredFeature<?, ?>> configuredFeature(String name) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, Genesis.id(name));
    }

    private static ResourceKey<PlacedFeature> placedFeature(String name) {
        return ResourceKey.create(Registries.PLACED_FEATURE, Genesis.id(name));
    }
}
