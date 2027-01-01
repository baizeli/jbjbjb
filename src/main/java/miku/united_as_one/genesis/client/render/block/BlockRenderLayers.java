package miku.united_as_one.genesis.client.render.block;

import com.tterrag.registrate.util.entry.FluidEntry;
import miku.united_as_one.genesis.content.block.BlockRegistry;
import miku.united_as_one.genesis.content.fluid.FluidRegistry;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.fluids.ForgeFlowingFluid;

public final class BlockRenderLayers {
    private BlockRenderLayers() {
    }

    public static void register() {
        ItemBlockRenderTypes.setRenderLayer(BlockRegistry.SOURCE_SAPLING.get(), RenderType.cutout());
        wood(BlockRegistry.SWAY_PLANKS);
        wood(BlockRegistry.QUIETNESS_PLANKS);
        wood(BlockRegistry.SOURCE_PLANKS);
        translucent(FluidRegistry.SOURCE_FLUID);
        translucent(FluidRegistry.BLACKWATER_FLUID);
        translucent(FluidRegistry.BLOOD_FLUID);
    }

    private static void wood(BlockRegistry.Planks planks) {
        ItemBlockRenderTypes.setRenderLayer(planks.door().get(), RenderType.cutout());
        ItemBlockRenderTypes.setRenderLayer(planks.trapdoor().get(), RenderType.cutout());
        ItemBlockRenderTypes.setRenderLayer(planks.leaves().get(), RenderType.cutoutMipped());
    }

    private static void translucent(FluidEntry<ForgeFlowingFluid.Flowing> fluid) {
        var layer = RenderType.translucent();
        ItemBlockRenderTypes.setRenderLayer(fluid.getSource(), layer);
        ItemBlockRenderTypes.setRenderLayer(fluid.get(), layer);
        fluid.getBlock().ifPresent(block -> ItemBlockRenderTypes.setRenderLayer(block, layer));
    }
}
