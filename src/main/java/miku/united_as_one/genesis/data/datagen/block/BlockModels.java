package miku.united_as_one.genesis.data.datagen.block;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateBlockstateProvider;
import miku.united_as_one.genesis.content.block.VerticalSlabBlock;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

public final class BlockModels {
    private BlockModels() {
    }

    public static void verticalSlab(DataGenContext<Block, VerticalSlabBlock> context,
                                    RegistrateBlockstateProvider provider, ResourceLocation texture) {
        var model = provider.models().withExistingParent(context.getName(), "block/block");
        var slab = model.element().from(0, 0, 0).to(16, 16, 8);
        slab.face(Direction.NORTH).uvs(0, 0, 16, 16).texture("#side").end();
        slab.face(Direction.SOUTH).uvs(16, 0, 0, 16).texture("#side").end();
        slab.face(Direction.UP).uvs(16, 0, 0, 8).texture("#top").end();
        slab.face(Direction.DOWN).uvs(16, 8, 0, 16).texture("#top").end();
        slab.face(Direction.WEST).uvs(8, 0, 16, 16).texture("#side").end();
        slab.face(Direction.EAST).uvs(0, 0, 8, 16).texture("#side").end();
        model.texture("particle", "#top").texture("side", texture).texture("bottom", texture).texture("top", texture);
        provider.horizontalBlock(context.get(), model);
    }
}
