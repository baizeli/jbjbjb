package miku.united_as_one.genesis.gametest.item;

import com.mojang.authlib.GameProfile;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.item.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ToolGameTests {
    private ToolGameTests() {
    }

    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void veinStopsAtDeniedBlock(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = miner(helper);
        var pick = ItemRegistry.VIOLET_PICKAXE.asStack();
        pick.enchant(Enchantments.SILK_TOUCH, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, pick);
        BlockPos center = helper.absolutePos(BlockPos.ZERO).atY(level.getMaxBuildHeight() - 30);
        var protectedPos = center.above(2);
        for (int i = 0; i < 4; i++) level.setBlockAndUpdate(center.above(i), Blocks.IRON_ORE.defaultBlockState());
        level.setBlockAndUpdate(center.west(), Blocks.GOLD_ORE.defaultBlockState());

        var deny = new Protection(player, protectedPos);
        MinecraftForge.EVENT_BUS.register(deny);
        try {
            helper.assertTrue(player.gameMode.destroyBlock(center), "original block broken normally");
            helper.assertTrue(level.isEmptyBlock(center.above()) && level.getBlockState(protectedPos).is(Blocks.IRON_ORE)
                    && level.getBlockState(center.above(3)).is(Blocks.IRON_ORE), "cannot mine through protected ore");
            helper.assertTrue(level.getBlockState(center.west()).is(Blocks.GOLD_ORE), "only matching ore");
            helper.assertTrue(count(helper, center, Items.IRON_ORE) == 2 && pick.getDamageValue() == 1,
                    "silk touch and one use for the vein");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(deny);
            for (int i = 0; i < 4; i++) level.removeBlock(center.above(i), false);
            level.removeBlock(center.west(), false);
            clear(helper, center);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void smeltOnSuccessfulHarvest(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = miner(helper);
        var pick = ItemRegistry.DIVINE_METAL_PICKAXE.asStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, pick);
        var pos = helper.absolutePos(BlockPos.ZERO).atY(level.getMaxBuildHeight() - 37);
        level.setBlockAndUpdate(pos, Blocks.IRON_ORE.defaultBlockState());
        helper.assertTrue(player.gameMode.destroyBlock(pos), "normal harvest");
        helper.assertTrue(count(helper, pos, Items.IRON_INGOT) == 1 && count(helper, pos, Items.RAW_IRON) == 0,
                "one smelted result without raw duplication");
        helper.assertTrue(pick.getDamageValue() == 1, "normal pickaxe wear");
        clear(helper, pos);
        helper.succeed();
    }

    public record Protection(FakePlayer player, BlockPos pos) {
        @SubscribeEvent
        public void protect(BlockEvent.BreakEvent event) {
            if (event.getPlayer() == player && event.getPos().equals(pos)) event.setCanceled(true);
        }
    }

    private static FakePlayer miner(GameTestHelper helper) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "ToolTest"));
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        return player;
    }

    private static int count(GameTestHelper helper, BlockPos pos, Item item) {
        int count = 0;
        for (var entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2))) {
            if (entity.getItem().is(item)) count += entity.getItem().getCount();
        }
        return count;
    }

    private static void clear(GameTestHelper helper, BlockPos pos) {
        for (var entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2))) entity.discard();
    }
}
