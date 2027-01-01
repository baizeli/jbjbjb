package miku.united_as_one.genesis.data.datagen.worldgen;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.worldgen.BiomeKeys;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.BiomeTagsProvider;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biomes;
import net.minecraftforge.common.data.ExistingFileHelper;

import java.util.concurrent.CompletableFuture;

public final class GenesisBiomeTagsProvider extends BiomeTagsProvider {
    public GenesisBiomeTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider,
                                    ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, Genesis.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        tag(DesertTower.BIOMES).add(Biomes.DESERT);

        tag(BiomeTags.IS_OVERWORLD).add(BiomeKeys.SOURCE_FOREST);
        tag(BiomeTags.IS_FOREST).add(BiomeKeys.SOURCE_FOREST);
        tag(BiomeTags.WITHOUT_PATROL_SPAWNS).add(BiomeKeys.SOURCE_FOREST);
        tag(BiomeTags.IS_NETHER).add(BiomeKeys.HORROR_FOREST);
        tag(BiomeTags.IS_FOREST).add(BiomeKeys.HORROR_FOREST);
        tag(BiomeTags.HAS_NETHER_FORTRESS).add(BiomeKeys.HORROR_FOREST);
        tag(BiomeTags.HAS_BASTION_REMNANT).add(BiomeKeys.HORROR_FOREST);
        tag(BiomeTags.HAS_RUINED_PORTAL_NETHER).add(BiomeKeys.HORROR_FOREST);
    }
}
