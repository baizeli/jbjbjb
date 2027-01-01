package miku.united_as_one.genesis.gametest.block;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.block.BlockRegistry;
import miku.united_as_one.genesis.content.block.VerticalSlabBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SlabGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void verticalSlabCollision(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        int families = 0;
        for (var block : ForgeRegistries.BLOCKS) {
            if (!(block instanceof VerticalSlabBlock slab)) continue;
            families++;
            var base = slab.defaultBlockState();
            helper.assertTrue(base.getFluidState().isEmpty(), "dry default");
            for (var facing : Direction.Plane.HORIZONTAL) {
                var state = base.setValue(VerticalSlabBlock.FACING, facing);
                var wet = state.setValue(VerticalSlabBlock.WATERLOGGED, true);
                var bounds = state.getCollisionShape(level, pos).bounds();
                helper.assertTrue(bounds.equals(wet.getCollisionShape(level, pos).bounds())
                        && bounds.getYsize() == 1 && bounds.getXsize() * bounds.getZsize() == 0.5
                        && bounds.getCenter().x == 0.5 + facing.getStepX() * 0.25
                        && bounds.getCenter().z == 0.5 + facing.getStepZ() * 0.25, "half slab " + facing);
                helper.assertTrue(wet.rotate(Rotation.CLOCKWISE_90).getValue(VerticalSlabBlock.FACING) == facing.getClockWise()
                        && wet.getFluidState().isSourceOfType(Fluids.WATER), "rotation and water");
            }
        }
        helper.assertTrue(families == 14, "all slab families");
        var portal = BlockRegistry.CHAOS_PORTAL.getDefaultState();
        helper.assertTrue(portal.getCollisionShape(level, pos).isEmpty()
                && portal.getDestroySpeed(level, pos) < 0, "portal pass-through");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void verticalSlabPlacement(GameTestHelper helper) {
        var player = helper.makeMockSurvivalPlayer();
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        var slab = (VerticalSlabBlock) ForgeRegistries.BLOCKS.getValue(Genesis.id("source_stone_vertical_slab"));
        var stack = new ItemStack(slab);
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
        for (var facing : Direction.Plane.HORIZONTAL) {
            var hit = new BlockHitResult(pos.getCenter().add(facing.getStepX() * 0.4, -0.5, facing.getStepZ() * 0.4),
                    Direction.UP, pos.below(), false);
            var state = slab.getStateForPlacement(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit));
            helper.assertTrue(state.getValue(VerticalSlabBlock.FACING) == facing
                    && state.getValue(VerticalSlabBlock.WATERLOGGED), "top face placement " + facing);
            level.setBlockAndUpdate(pos, state);
            var bucket = slab.pickupBlock(level, pos, state);
            helper.assertTrue(bucket.is(Items.WATER_BUCKET) && level.getFluidState(pos).isEmpty(), "drain slab");
            level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
        }
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        helper.succeed();
    }
}
