package miku.united_as_one.genesis.compat.terrablender;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.block.BlockRegistry;
import miku.united_as_one.genesis.content.worldgen.BiomeKeys;
import net.minecraft.world.level.levelgen.SurfaceRules;
import terrablender.api.Regions;
import terrablender.api.SurfaceRuleManager;

public final class GenesisTerraBlender {
    private GenesisTerraBlender() {
    }

    public static void registerBiomes() {
        Regions.register(new SourceForestRegion(Genesis.id("source_forest_overworld"), 1));
        Regions.register(new HorrorForestRegion(Genesis.id("horror_forest_nether"), 1));
        SurfaceRuleManager.addSurfaceRules(
                SurfaceRuleManager.RuleCategory.NETHER,
                Genesis.MOD_ID,
                horrorForestSurface()
        );
    }

    private static SurfaceRules.RuleSource horrorForestSurface() {
        return SurfaceRules.ifTrue(SurfaceRules.isBiome(BiomeKeys.HORROR_FOREST), SurfaceRules.sequence(
                SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR, SurfaceRules.state(BlockRegistry.QUIETNESS_GRASS.getDefaultState())),
                SurfaceRules.ifTrue(SurfaceRules.UNDER_FLOOR, SurfaceRules.state(BlockRegistry.GENESIS_DIRT.getDefaultState()))
        ));
    }
}
