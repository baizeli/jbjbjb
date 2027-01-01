package miku.united_as_one.genesis.data.datagen.worldgen;

import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.registries.ForgeRegistries;

public final class WorldgenData {
    private WorldgenData() {
    }

    public static RegistrySetBuilder register(RegistrySetBuilder builder) {
        return builder
                .add(Registries.CONFIGURED_FEATURE, context -> {
                    ForestFeatures.configure(context);
                    OreFeatures.configure(context);
                })
                .add(Registries.PLACED_FEATURE, context -> {
                    ForestFeatures.place(context);
                    OreFeatures.place(context);
                })
                .add(ForgeRegistries.Keys.BIOME_MODIFIERS, OreFeatures::addToBiomes)
                .add(Registries.BIOME, ForestBiomes::bootstrap)
                .add(Registries.TEMPLATE_POOL, DesertTower::pools)
                .add(Registries.STRUCTURE, DesertTower::structures)
                .add(Registries.STRUCTURE_SET, DesertTower::sets);
    }
}
