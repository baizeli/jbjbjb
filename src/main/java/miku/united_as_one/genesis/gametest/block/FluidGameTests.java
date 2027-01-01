package miku.united_as_one.genesis.gametest.block;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.fluid.BlackwaterEvents;
import miku.united_as_one.genesis.content.fluid.FluidRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FluidGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void bucketAndSourceConversion(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        for (var wall : List.of(pos.below(), pos.north(), pos.south())) {
            level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        }
        for (var entry : List.of(FluidRegistry.SOURCE_FLUID, FluidRegistry.BLACKWATER_FLUID, FluidRegistry.BLOOD_FLUID)) {
            var source = entry.getSource();
            var bucket = (BucketItem) entry.getBucket().orElseThrow();
            helper.assertTrue(source.defaultFluidState().is(FluidTags.WATER)
                    && entry.get().defaultFluidState().is(FluidTags.WATER), "water tags");
            helper.assertTrue(source.getPickupSound().orElseThrow() == SoundEvents.BUCKET_FILL
                    && source.getFluidType().getSound(SoundActions.BUCKET_EMPTY) == SoundEvents.BUCKET_EMPTY, "bucket sounds");
            helper.assertTrue(bucket.emptyContents(null, level, pos, null)
                    && level.getFluidState(pos).isSourceOfType(source), "place from bucket");
            var block = level.getBlockState(pos);
            helper.assertTrue(((BucketPickup) block.getBlock()).pickupBlock(level, pos, block).is(bucket)
                    && level.getFluidState(pos).isEmpty(), "pick up source");
            level.setBlockAndUpdate(pos.east(), source.defaultFluidState().createLegacyBlock());
            level.setBlockAndUpdate(pos.west(), source.defaultFluidState().createLegacyBlock());
            level.setBlockAndUpdate(pos, entry.get().getFlowing(7, false).createLegacyBlock());
            level.getFluidState(pos).tick(level, pos);
            helper.assertTrue(level.getFluidState(pos).isSourceOfType(source), "two sources restore the middle");
            for (var cell : List.of(pos, pos.east(), pos.west())) level.setBlockAndUpdate(cell, Blocks.AIR.defaultBlockState());
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void blackwaterDamage(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        var player = helper.makeMockSurvivalPlayer();
        player.setPos(pos.getCenter());
        float initial = player.getHealth();
        var end = new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player);
        var blackwater = FluidRegistry.BLACKWATER_FLUID;
        player.tickCount = 10;
        level.setBlockAndUpdate(pos, blackwater.get().getFlowing(7, false).createLegacyBlock());
        BlackwaterEvents.onPlayerTick(end);
        level.setBlockAndUpdate(pos, blackwater.getSource().defaultFluidState().createLegacyBlock());
        BlackwaterEvents.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, player));
        player.tickCount = 9;
        BlackwaterEvents.onPlayerTick(end);
        player.tickCount = 10;
        player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 40));
        BlackwaterEvents.onPlayerTick(end);
        helper.assertTrue(player.getHealth() == initial, "flow, phase, interval and breathing immunity");
        player.removeEffect(MobEffects.WATER_BREATHING);
        BlackwaterEvents.onPlayerTick(end);
        helper.assertTrue(player.getHealth() == initial - 4, "source damage");
        helper.succeed();
    }
}
