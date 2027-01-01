package miku.united_as_one.genesis.content.block;

import com.tterrag.registrate.util.DataIngredient;
import com.tterrag.registrate.util.entry.BlockEntry;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.item.CreativeTabRegistry;
import miku.united_as_one.genesis.data.datagen.block.BlockModels;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraftforge.common.Tags;
import org.jetbrains.annotations.Nullable;

/** Register each family once. Keep only the entries used by gameplay or the renderer. */
final class BlockFamilies {
    private BlockFamilies() {
    }

    static BlockEntry<Block> simple(String name, Block copy, TagKey<Block> blocks, TagKey<Item> items, TagKey<Block> tool) {
        return Genesis.L2_REGISTRATE.block(name, Block::new)
                .initialProperties(() -> copy)
                .blockstate((ctx, pvd) -> pvd.simpleBlock(ctx.get()))
                .tag(tool, blocks)
                .item()
                .tab(CreativeTabRegistry.GENIUS_GENESIS_BLOCK)
                .tag(items)
                .build()
                .register();
    }

    static BlockEntry<Block> stone(String name, Block copy) {
        return simple(name, copy, Tags.Blocks.STONE, Tags.Items.STONE, BlockTags.MINEABLE_WITH_PICKAXE);
    }

    static BlockEntry<Block> masonry(String name, Block copy) {
        var base = stone(name, copy);
        var texture = Genesis.id("block/" + name);
        steps(name, base, texture, BlockTags.MINEABLE_WITH_PICKAXE);
        Genesis.L2_REGISTRATE.block(name + "_wall", WallBlock::new)
                .initialProperties(base)
                .blockstate((ctx, pvd) -> pvd.wallBlock(ctx.get(), texture))
                .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.WALLS)
                .item()
                .tab(CreativeTabRegistry.GENIUS_GENESIS_BLOCK)
                .tag(ItemTags.WALLS)
                .model((ctx, pvd) -> pvd.wallInventory(ctx.getName(), texture))
                .build()
                .recipe((ctx, prov) -> prov.wall(
                        DataIngredient.items(base.get()), RecipeCategory.BUILDING_BLOCKS, ctx))
                .register();
        return base;
    }

    private static void steps(String name, BlockEntry<Block> base, ResourceLocation texture, TagKey<Block> minable) {
        boolean stonecutting = minable.equals(BlockTags.MINEABLE_WITH_PICKAXE);
        Genesis.L2_REGISTRATE.block(name + "_stairs", p -> new StairBlock(base::getDefaultState, p))
                .initialProperties(base)
                .blockstate((ctx, pvd) -> pvd.stairsBlock(ctx.get(), texture))
                .tag(minable, BlockTags.STAIRS)
                .item()
                .tab(CreativeTabRegistry.GENIUS_GENESIS_BLOCK)
                .tag(ItemTags.STAIRS)
                .build()
                .recipe((ctx, prov) -> prov.stairs(
                        DataIngredient.items(base.get()), RecipeCategory.BUILDING_BLOCKS, ctx, null, stonecutting))
                .register();
        Genesis.L2_REGISTRATE.block(name + "_slab", SlabBlock::new)
                .initialProperties(base)
                .blockstate((ctx, pvd) -> pvd.slabBlock(ctx.get(), base.getId(), texture))
                .tag(minable, BlockTags.SLABS)
                .item()
                .tab(CreativeTabRegistry.GENIUS_GENESIS_BLOCK)
                .tag(ItemTags.SLABS)
                .build()
                .recipe((ctx, prov) -> prov.slab(
                        DataIngredient.items(base.get()), RecipeCategory.BUILDING_BLOCKS, ctx, null, stonecutting))
                .register();
        Genesis.L2_REGISTRATE.block(name + "_vertical_slab", VerticalSlabBlock::new)
                .initialProperties(base)
                .blockstate((ctx, pvd) -> BlockModels.verticalSlab(ctx, pvd, texture))
                .tag(minable)
                .item()
                .tab(CreativeTabRegistry.GENIUS_GENESIS_BLOCK)
                .build()
                .recipe((ctx, prov) -> prov.singleItem(
                        DataIngredient.items(base.get()), RecipeCategory.BUILDING_BLOCKS, ctx, 1, 2))
                .register();
    }

    static BlockRegistry.Planks planks(String name) {
        var base = simple(name + "_planks", Blocks.OAK_PLANKS, BlockTags.PLANKS, ItemTags.PLANKS, BlockTags.MINEABLE_WITH_AXE);
        var texture = Genesis.id("block/" + name + "_planks");
        steps(name, base, texture, BlockTags.MINEABLE_WITH_AXE);
        var trapdoor = Genesis.L2_REGISTRATE.block(name + "_trapdoor", p -> new TrapDoorBlock(p, BlockSetType.OAK))
                .initialProperties(base)
                .blockstate((ctx, pvd) -> pvd.trapdoorBlockWithRenderType(
                        ctx.get(),
                        pvd.modLoc("block/" + ctx.getName()),
                        true,
                        "cutout_mipped"
                ))
                .tag(BlockTags.MINEABLE_WITH_AXE, BlockTags.WOODEN_TRAPDOORS)
                .item()
                .tab(CreativeTabRegistry.GENIUS_GENESIS_BLOCK)
                .tag(ItemTags.WOODEN_TRAPDOORS)
                .model((ctx, pvd) -> pvd.trapdoorBottom(ctx.getName(), pvd.modLoc("block/" + ctx.getName())))
                .build()
                .recipe((ctx, prov) -> prov.trapDoor(
                        DataIngredient.items(base.get()), RecipeCategory.REDSTONE, ctx, null))
                .register();
        var door = Genesis.L2_REGISTRATE.block(name + "_door", properties -> new DoorBlock(properties, BlockSetType.OAK))
                .initialProperties(base)
                .blockstate((ctx, pvd) -> pvd.doorBlock(
                        ctx.get(),
                        pvd.modLoc("block/" + ctx.getName() + "_bottom"),
                        pvd.modLoc("block/" + ctx.getName() + "_top")
                ))
                .tag(BlockTags.MINEABLE_WITH_AXE, BlockTags.WOODEN_DOORS)
                .item()
                .tab(CreativeTabRegistry.GENIUS_GENESIS_BLOCK)
                .tag(ItemTags.WOODEN_DOORS)
                .model((ctx, pvd) -> pvd.withExistingParent(ctx.getName(), "item/generated")
                        .texture("layer0", pvd.modLoc("item/" + ctx.getName())))
                .build()
                .recipe((ctx, prov) -> prov.door(
                        DataIngredient.items(base.get()), RecipeCategory.REDSTONE, ctx, null))
                .register();
        var leaves = Genesis.L2_REGISTRATE.block(name + "_leaves", LeavesBlock::new)
                .initialProperties(() -> Blocks.OAK_LEAVES)
                .blockstate((ctx, pvd) -> pvd.simpleBlock(ctx.get(), pvd.models().leaves(ctx.getName(), pvd.modLoc("block/" + name + "_leaves"))))
                .tag(BlockTags.LEAVES)
                .item()
                .tab(CreativeTabRegistry.GENIUS_GENESIS_BLOCK)
                .tag(ItemTags.LEAVES)
                .build()
                .register();
        Genesis.L2_REGISTRATE.block(name + "_fence", FenceBlock::new)
                .initialProperties(base)
                .blockstate((ctx, pvd) -> pvd.fenceBlock(ctx.get(), texture))
                .tag(BlockTags.MINEABLE_WITH_AXE, BlockTags.WOODEN_FENCES)
                .item()
                .tab(CreativeTabRegistry.GENIUS_GENESIS_BLOCK)
                .tag(ItemTags.WOODEN_FENCES)
                .model((ctx, pvd) -> pvd.fenceInventory(ctx.getName(), texture))
                .build()
                .recipe((ctx, prov) -> prov.fence(
                        DataIngredient.items(base.get()), RecipeCategory.DECORATIONS, ctx, null))
                .register();
        return new BlockRegistry.Planks(base, door, trapdoor, leaves);
    }

    static BlockEntry<RotatedPillarBlock> logs(String name) {
        var log = pillar(name + "_log", null);
        pillar("stripped_" + name + "_log", null);
        pillar(name + "_wood", Genesis.id("block/" + name + "_log"));
        pillar("stripped_" + name + "_wood", Genesis.id("block/stripped_" + name + "_log"));
        return log;
    }

    private static BlockEntry<RotatedPillarBlock> pillar(String name, @Nullable ResourceLocation bark) {
        return Genesis.L2_REGISTRATE.block(name, RotatedPillarBlock::new)
                .initialProperties(() -> Blocks.OAK_LOG)
                .blockstate((ctx, pvd) -> {
                    if (bark == null) pvd.logBlock(ctx.get());
                    else pvd.axisBlock(ctx.get(), bark, bark);
                })
                .tag(BlockTags.MINEABLE_WITH_AXE, BlockTags.LOGS)
                .item()
                .tab(CreativeTabRegistry.GENIUS_GENESIS_BLOCK)
                .tag(ItemTags.LOGS)
                .build()
                .register();
    }

    static BlockEntry<Block> dirt(String name) {
        return simple(name + "_dirt", Blocks.DIRT, BlockTags.DIRT, ItemTags.DIRT, BlockTags.MINEABLE_WITH_SHOVEL);
    }

    static BlockEntry<GrassBlock> grass(String name, BlockEntry<Block> base) {
        return Genesis.L2_REGISTRATE.block(name + "_grass_block", GrassBlock::new)
                .initialProperties(() -> Blocks.GRASS_BLOCK)
                .blockstate((ctx, pvd) -> pvd.simpleBlock(ctx.get(), pvd.models()
                        .withExistingParent(ctx.getName(), "block/grass_block")
                        .texture("top", pvd.modLoc("block/" + name + "_grass_block_top"))
                        .texture("side", pvd.modLoc("block/" + ctx.getName()))
                        .texture("bottom", pvd.modLoc("block/" + base.getId().getPath()))
                        .texture("particle", pvd.modLoc("block/" + base.getId().getPath()))
                        .texture("overlay", pvd.modLoc("block/" + ctx.getName()))
                ))
                .tag(BlockTags.MINEABLE_WITH_SHOVEL, BlockTags.DIRT)
                .item()
                .tab(CreativeTabRegistry.GENIUS_GENESIS_BLOCK)
                .build()
                .register();
    }
}
