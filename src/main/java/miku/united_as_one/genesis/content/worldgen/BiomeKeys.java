package miku.united_as_one.genesis.content.worldgen;

import miku.united_as_one.genesis.Genesis;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

public final class BiomeKeys {
    public static final ResourceKey<Biome> SOURCE_FOREST = ResourceKey.create(Registries.BIOME, Genesis.id("source_forest"));
    public static final ResourceKey<Biome> HORROR_FOREST = ResourceKey.create(Registries.BIOME, Genesis.id("horror_forest"));

    private BiomeKeys() {
    }
}
