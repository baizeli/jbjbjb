package miku.united_as_one.genesis.gametest.block;

import io.redspace.ironsspellbooks.registries.ItemRegistry;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.block.BlockRegistry;
import miku.united_as_one.genesis.content.block.cauldron.ArcaneCauldronBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
import static net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CauldronGameTests {
    private static ArcaneCauldronBlockEntity cauldron(GameTestHelper helper) {
        var pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, BlockRegistry.ARCANE_CAULDRON.get());
        return (ArcaneCauldronBlockEntity) helper.getBlockEntity(pos);
    }

    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void layersAndCapabilityLifecycle(GameTestHelper helper) {
        var table = cauldron(helper);
        var cap = table.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP);
        var fluids = cap.orElseThrow(IllegalStateException::new);
        for (int i = 0; i < 4; i++) {
            var water = tagged(i, 200);
            helper.assertTrue(fluids.fill(water, SIMULATE) == 200 && table.getFluidAmount() == i * 200, "read-only fill");
            helper.assertTrue(fluids.fill(water, EXECUTE) == 200 && water.getAmount() == 200, "execute fill");
        }
        helper.assertTrue(fluids.fill(tagged(4, 100), EXECUTE) == 0, "at most four distinct layers");
        helper.assertTrue(fluids.fill(tagged(1, 500), EXECUTE) == 200 && table.getFluidAmount() == 1000, "shared capacity");
        var before = table.saveWithoutMetadata();
        helper.assertTrue(fluids.drain(tagged(1, 400), SIMULATE).getAmount() == 400
                && before.equals(table.saveWithoutMetadata()), "read-only targeted drain");
        fluids.drain(tagged(1, 400), EXECUTE);
        helper.assertTrue(table.layerCount() == 3 && table.layer(1).isFluidEqual(tagged(2, 200))
                && fluids.drain(1000, SIMULATE).isFluidEqual(tagged(3, 200)), "layer order and top drain");
        table.load(before);
        helper.assertTrue(table.getFluidAmount() == 1000 && table.layer(1).getAmount() == 400, "save and restore layers");
        table.invalidateCaps();
        helper.assertTrue(!cap.isPresent(), "old handler invalidated");
        table.reviveCaps();
        helper.assertTrue(table.getCapability(ForgeCapabilities.FLUID_HANDLER).isPresent(), "revived fluid capability");
        helper.succeed();
    }

    private static FluidStack tagged(int id, int amount) {
        var fluid = new FluidStack(Fluids.WATER, amount);
        fluid.getOrCreateTag().putInt("Layer", id);
        return fluid;
    }

    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void cookingAndSidedAutomation(GameTestHelper helper) {
        var table = cauldron(helper);
        var top = table.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).orElseThrow(IllegalStateException::new);
        var bottom = table.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.DOWN).orElseThrow(IllegalStateException::new);
        var fluid = table.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(IllegalStateException::new);
        var essence = new ItemStack(ItemRegistry.ARCANE_ESSENCE.get(), 2);
        var pair = new ItemStack(Items.DIAMOND, 2);
        helper.assertTrue(top.getSlots() == 9 && bottom.insertItem(8, pair, false).getCount() == 2
                && !top.insertItem(8, essence, false).isEmpty(), "reject bottom input and catalysts");
        helper.assertTrue(top.insertItem(8, pair, true).getCount() == 1 && table.isEmpty(), "simulated ninth slot");
        helper.assertTrue(top.insertItem(8, pair, false).getCount() == 1 && top.extractItem(8, 1, false).isEmpty(),
                "one per slot, no top extraction");
        fluid.fill(new FluidStack(Fluids.WATER, 250), EXECUTE);
        tick(helper, table, 57);
        fluid.drain(250, EXECUTE);
        tick(helper, table, 1);
        fluid.fill(new FluidStack(Fluids.WATER, 250), EXECUTE);
        tick(helper, table, 60);
        var save = table.saveWithoutMetadata();
        helper.assertTrue(save.getIntArray("CookTimes")[8] == 60 && !table.getUpdateTag().contains("CookTimes"),
                "dry reset, persist progress without syncing it");
        table.clearContent();
        table.load(save);
        tick(helper, table, 39);
        helper.assertTrue(!table.canCraftWith(essence), "not ready at tick 99");
        tick(helper, table, 1);
        helper.assertTrue(table.canCraftWith(essence), "ready at tick 100");
        var player = helper.makeMockSurvivalPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, essence);
        var pos = table.getBlockPos();
        table.getBlockState().use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
        helper.assertTrue(essence.getCount() == 1 && table.getFluidAmount() == 0, "exactly one catalyst and 250 mB");
        helper.assertTrue(bottom.extractItem(8, 1, true).is(Items.EMERALD) && !table.isEmpty(), "simulate extraction");
        helper.assertTrue(bottom.extractItem(8, 1, false).is(Items.EMERALD) && table.isEmpty(), "bottom output");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void bottleRequiresFullMeasure(GameTestHelper helper) {
        var table = cauldron(helper);
        var fluid = table.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(IllegalStateException::new);
        fluid.fill(new FluidStack(Fluids.WATER, 249), EXECUTE);
        var player = helper.makeMockSurvivalPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        var pos = table.getBlockPos();
        var hit = new BlockHitResult(pos.getCenter(), Direction.UP, pos, false);
        table.getBlockState().use(helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(table.getFluidAmount() == 249 && player.getMainHandItem().is(Items.GLASS_BOTTLE),
                "partial bottle stays in tank");
        fluid.fill(new FluidStack(Fluids.WATER, 1), EXECUTE);
        table.getBlockState().use(helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(table.getFluidAmount() == 0 && player.getMainHandItem().is(Items.POTION), "one full bottle");
        table.getBlockState().use(helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(table.getFluidAmount() == 250 && player.getMainHandItem().is(Items.GLASS_BOTTLE),
                "pour one potion back");
        helper.succeed();
    }

    private static void tick(GameTestHelper helper, ArcaneCauldronBlockEntity table, int ticks) {
        for (int i = 0; i < ticks; i++) {
            ArcaneCauldronBlockEntity.serverTick(helper.getLevel(), table.getBlockPos(), table.getBlockState(), table);
        }
    }

    private CauldronGameTests() {
    }
}
