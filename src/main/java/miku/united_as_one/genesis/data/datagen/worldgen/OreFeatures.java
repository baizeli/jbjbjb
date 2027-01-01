package miku.united_as_one.genesis.data.datagen.worldgen;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.block.BlockRegistry;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.TagMatchTest;
import net.minecraftforge.common.world.BiomeModifier;
import net.minecraftforge.common.world.ForgeBiomeModifiers;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

final class OreFeatures {
    private static final ResourceKey<ConfiguredFeature<?, ?>> ORE_ARCANE_CRYSTAL_SMALL = configuredFeature("ore_arcane_crystal_small");
    private static final ResourceKey<ConfiguredFeature<?, ?>> ORE_ARCANE_CRYSTAL_LARGE = configuredFeature("ore_arcane_crystal_large");
    private static final ResourceKey<ConfiguredFeature<?, ?>> ORE_ARCANE_CRYSTAL_BURIED = configuredFeature("ore_arcane_crystal_buried");
    private static final ResourceKey<ConfiguredFeature<?, ?>> ORE_DIVINE_METAL = configuredFeature("ore_divine_metal");
    private static final ResourceKey<ConfiguredFeature<?, ?>> ORE_VIOLET_GALAXY = configuredFeature("ore_violet_galaxy");
    private static final ResourceKey<PlacedFeature> ORE_ARCANE_CRYSTAL_PLACED = placedFeature("ore_arcane_crystal");
    private static final ResourceKey<PlacedFeature> ORE_ARCANE_CRYSTAL_LARGE_PLACED = placedFeature("ore_arcane_crystal_large");
    private static final ResourceKey<PlacedFeature> ORE_ARCANE_CRYSTAL_BURIED_PLACED = placedFeature("ore_arcane_crystal_buried");
    private static final ResourceKey<PlacedFeature> ORE_DIVINE_METAL_PLACED = placedFeature("ore_divine_metal");
    private static final ResourceKey<PlacedFeature> ORE_VIOLET_GALAXY_PLACED = placedFeature("ore_violet_galaxy");
    private OreFeatures() {
    }

    static void configure(BootstapContext<ConfiguredFeature<?, ?>> context) {
        RuleTest stoneOreReplaceables = new TagMatchTest(BlockTags.STONE_ORE_REPLACEABLES);
        RuleTest deepslateOreReplaceables = new TagMatchTest(BlockTags.DEEPSLATE_ORE_REPLACEABLES);
        RuleTest netherOreReplaceables = new TagMatchTest(BlockTags.BASE_STONE_NETHER);
        RuleTest endOreReplaceables = new BlockMatchTest(Blocks.END_STONE);
        List<OreConfiguration.TargetBlockState> arcaneCrystalTargets = List.of(
                OreConfiguration.target(stoneOreReplaceables, BlockRegistry.ARCANE_CRYSTAL_ORE.getDefaultState()),
                OreConfiguration.target(deepslateOreReplaceables, BlockRegistry.ARCANE_CRYSTAL_ORE_DEEPSLATE.getDefaultState())
        );

        context.register(ORE_ARCANE_CRYSTAL_SMALL, new ConfiguredFeature<>(
                Feature.ORE,
                new OreConfiguration(arcaneCrystalTargets, 4, 0.5F)
        ));
        context.register(ORE_ARCANE_CRYSTAL_LARGE, new ConfiguredFeature<>(
                Feature.ORE,
                new OreConfiguration(arcaneCrystalTargets, 12, 0.7F)
        ));
        context.register(ORE_ARCANE_CRYSTAL_BURIED, new ConfiguredFeature<>(
                Feature.ORE,
                new OreConfiguration(arcaneCrystalTargets, 8, 1.0F)
        ));
        context.register(ORE_DIVINE_METAL, new ConfiguredFeature<>(
                Feature.ORE,
                new OreConfiguration(netherOreReplaceables, BlockRegistry.DIVINE_METAL_ORE.getDefaultState(), 3, 1.0F)
        ));
        context.register(ORE_VIOLET_GALAXY, new ConfiguredFeature<>(
                Feature.ORE,
                new OreConfiguration(endOreReplaceables, BlockRegistry.VIOLET_GALAXY_ORE.getDefaultState(), 3, 1.0F)
        ));
    }

    static void place(BootstapContext<PlacedFeature> context) {
        var configuredFeatures = context.lookup(Registries.CONFIGURED_FEATURE);
        context.register(ORE_ARCANE_CRYSTAL_PLACED, new PlacedFeature(
                configuredFeatures.getOrThrow(ORE_ARCANE_CRYSTAL_SMALL),
                orePlacement(CountPlacement.of(4), diamondHeight())
        ));
        context.register(ORE_ARCANE_CRYSTAL_LARGE_PLACED, new PlacedFeature(
                configuredFeatures.getOrThrow(ORE_ARCANE_CRYSTAL_LARGE),
                orePlacement(RarityFilter.onAverageOnceEvery(18), diamondHeight())
        ));
        context.register(ORE_ARCANE_CRYSTAL_BURIED_PLACED, new PlacedFeature(
                configuredFeatures.getOrThrow(ORE_ARCANE_CRYSTAL_BURIED),
                orePlacement(CountPlacement.of(2), diamondHeight())
        ));
        context.register(ORE_DIVINE_METAL_PLACED, new PlacedFeature(
                configuredFeatures.getOrThrow(ORE_DIVINE_METAL),
                orePlacement(CountPlacement.of(7), HeightRangePlacement.uniform(
                        VerticalAnchor.absolute(8), VerticalAnchor.absolute(33)))
        ));
        context.register(ORE_VIOLET_GALAXY_PLACED, new PlacedFeature(
                configuredFeatures.getOrThrow(ORE_VIOLET_GALAXY),
                orePlacement(CountPlacement.of(7), HeightRangePlacement.uniform(
                        VerticalAnchor.absolute(30), VerticalAnchor.absolute(80)))
        ));
    }

    private static PlacementModifier diamondHeight() {
        return HeightRangePlacement.triangle(VerticalAnchor.aboveBottom(-80), VerticalAnchor.aboveBottom(80));
    }

    private static List<PlacementModifier> orePlacement(PlacementModifier count, PlacementModifier heightRange) {
        return List.of(count, InSquarePlacement.spread(), heightRange, BiomeFilter.biome());
    }

    private static ResourceKey<ConfiguredFeature<?, ?>> configuredFeature(String name) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, Genesis.id(name));
    }

    private static ResourceKey<PlacedFeature> placedFeature(String name) {
        return ResourceKey.create(Registries.PLACED_FEATURE, Genesis.id(name));
    }

    static void addToBiomes(BootstapContext<BiomeModifier> context) {
        HolderGetter<Biome> biomes = context.lookup(Registries.BIOME);
        HolderGetter<PlacedFeature> placedFeatures = context.lookup(Registries.PLACED_FEATURE);

        context.register(biomeModifier("add_arcane_crystal_ore"), new ForgeBiomeModifiers.AddFeaturesBiomeModifier(
                biomes.getOrThrow(BiomeTags.IS_OVERWORLD),
                HolderSet.direct(
                        placedFeatures.getOrThrow(ORE_ARCANE_CRYSTAL_PLACED),
                        placedFeatures.getOrThrow(ORE_ARCANE_CRYSTAL_LARGE_PLACED),
                        placedFeatures.getOrThrow(ORE_ARCANE_CRYSTAL_BURIED_PLACED)
                ),
                GenerationStep.Decoration.UNDERGROUND_ORES
        ));
        context.register(biomeModifier("add_divine_metal_ore"), new ForgeBiomeModifiers.AddFeaturesBiomeModifier(
                biomes.getOrThrow(BiomeTags.IS_NETHER),
                HolderSet.direct(placedFeatures.getOrThrow(ORE_DIVINE_METAL_PLACED)),
                GenerationStep.Decoration.UNDERGROUND_ORES
        ));
        context.register(biomeModifier("add_violet_galaxy_ore"), new ForgeBiomeModifiers.AddFeaturesBiomeModifier(
                biomes.getOrThrow(BiomeTags.IS_END),
                HolderSet.direct(placedFeatures.getOrThrow(ORE_VIOLET_GALAXY_PLACED)),
                GenerationStep.Decoration.UNDERGROUND_ORES
        ));
    }

    private static ResourceKey<BiomeModifier> biomeModifier(String name) {
        return ResourceKey.create(ForgeRegistries.Keys.BIOME_MODIFIERS, Genesis.id(name));
    }
}
