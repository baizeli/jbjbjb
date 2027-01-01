package miku.united_as_one.genesis.data.datagen.worldgen;

import com.mojang.datafixers.util.Pair;
import miku.united_as_one.genesis.Genesis;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstapContext;
import net.minecraft.data.worldgen.Pools;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.heightproviders.ConstantHeight;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;

import java.util.List;
import java.util.Map;

final class DesertTower {
    private static final int SPACING = 32;
    private static final int SEPARATION = 12;
    private static final int SALT = 1837429147;
    private static final ResourceLocation ID = Genesis.id("desert_tower");
    private static final ResourceKey<StructureTemplatePool> POOL = ResourceKey.create(Registries.TEMPLATE_POOL, ID);
    private static final ResourceKey<Structure> STRUCTURE = ResourceKey.create(Registries.STRUCTURE, ID);
    private static final ResourceKey<StructureSet> SET = ResourceKey.create(Registries.STRUCTURE_SET, ID);
    static final TagKey<Biome> BIOMES = TagKey.create(Registries.BIOME, Genesis.id("has_structure/desert_tower"));

    private DesertTower() {
    }

    static void pools(BootstapContext<StructureTemplatePool> context) {
        HolderGetter<StructureTemplatePool> templatePools = context.lookup(Registries.TEMPLATE_POOL);
        Holder<StructureTemplatePool> emptyPool = templatePools.getOrThrow(Pools.EMPTY);

        context.register(POOL, new StructureTemplatePool(
                emptyPool,
                List.of(Pair.of(StructurePoolElement.single(ID.toString()), 1)),
                StructureTemplatePool.Projection.RIGID
        ));
    }

    static void structures(BootstapContext<Structure> context) {
        HolderGetter<Biome> biomes = context.lookup(Registries.BIOME);
        HolderGetter<StructureTemplatePool> templatePools = context.lookup(Registries.TEMPLATE_POOL);

        context.register(STRUCTURE, new JigsawStructure(
                new Structure.StructureSettings(
                        biomes.getOrThrow(BIOMES),
                        Map.of(),
                        GenerationStep.Decoration.SURFACE_STRUCTURES,
                        TerrainAdjustment.BEARD_THIN
                ),
                templatePools.getOrThrow(POOL),
                1,
                ConstantHeight.of(VerticalAnchor.absolute(0)),
                false,
                Heightmap.Types.WORLD_SURFACE_WG
        ));
    }

    static void sets(BootstapContext<StructureSet> context) {
        HolderGetter<Structure> structures = context.lookup(Registries.STRUCTURE);

        context.register(SET, new StructureSet(
                List.of(StructureSet.entry(structures.getOrThrow(STRUCTURE), 1)),
                new RandomSpreadStructurePlacement(
                        SPACING,
                        SEPARATION,
                        RandomSpreadType.LINEAR,
                        SALT
                )
        ));
    }
}
