package miku.united_as_one.genesis.content.worldgen;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.worldgen.tree.QuietnessHorrorTreeFeature;
import miku.united_as_one.genesis.content.worldgen.tree.SourceSkyrisTreeFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class FeatureRegistry {
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, Genesis.MOD_ID);

    public static final ResourceKey<ConfiguredFeature<?, ?>> SOURCE_TREE =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, Genesis.id("source_tree"));

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> SOURCE_FOREST_TERRAIN = FEATURES.register(
            "source_forest_terrain",
            () -> new SourceForestTerrainFeature(NoneFeatureConfiguration.CODEC)
    );
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> SOURCE_SKYRIS_TREE = FEATURES.register(
            "source_skyris_tree",
            () -> new SourceSkyrisTreeFeature(NoneFeatureConfiguration.CODEC)
    );
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> QUIETNESS_HORROR_TREE = FEATURES.register(
            "quietness_horror_tree",
            () -> new QuietnessHorrorTreeFeature(NoneFeatureConfiguration.CODEC)
    );

    private FeatureRegistry() {
    }

    public static void register(IEventBus modBus) {
        FEATURES.register(modBus);
    }
}
