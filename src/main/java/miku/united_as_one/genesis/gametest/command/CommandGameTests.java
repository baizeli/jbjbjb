package miku.united_as_one.genesis.gametest.command;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.commands.LoadedOreSearch;
import miku.united_as_one.genesis.content.block.BlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CommandGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void permissionsAndNearestOre(GameTestHelper helper) throws CommandSyntaxException {
        var level = helper.getLevel();
        var dispatcher = level.getServer().getCommands().getDispatcher();
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "OreFinder"));
        var origin = helper.absolutePos(new BlockPos(1, 1, 1));
        player.setPos(origin.getCenter());
        var source = player.createCommandSourceStack().withSuppressedOutput();
        for (String name : new String[]{"genesis", "source_forest_tp"}) {
            var command = dispatcher.getRoot().getChild(name);
            helper.assertTrue(command != null && !command.canUse(source.withPermission(1))
                    && command.canUse(source.withPermission(2)), "permission for " + name);
        }

        var ore = BlockRegistry.ARCANE_CRYSTAL_ORE.getDefaultState();
        level.setBlockAndUpdate(origin.east(), ore);
        level.setBlockAndUpdate(origin.west(), ore);
        level.setBlockAndUpdate(origin.above(), BlockRegistry.VIOLET_GALAXY_ORE.getDefaultState());
        var nearest = LoadedOreSearch.find(level, origin, LoadedOreSearch.Target.ALL, 1);
        helper.assertTrue(nearest != null && nearest.pos().equals(origin.west())
                && nearest.distanceSquared() == 1, "tie breaks west before higher and east");
        helper.assertTrue(dispatcher.execute("genesis nearest_ore all 1", source.withPermission(2)) == 1,
                "dispatcher reaches search");
        level.setBlockAndUpdate(origin.west(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(origin.east(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(origin.above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(origin.south().east(), ore);
        var corner = LoadedOreSearch.find(level, origin, LoadedOreSearch.Target.ALL, 1);
        helper.assertTrue(corner != null && corner.distanceSquared() == 2, "inclusive square window");
        level.setBlockAndUpdate(origin, ore);
        var exact = LoadedOreSearch.find(level, origin, LoadedOreSearch.Target.ALL, 1);
        helper.assertTrue(exact != null && exact.distanceSquared() == 0, "zero distance");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void oreSearchDoesNotLoadChunks(GameTestHelper helper) {
        var level = helper.getLevel();
        var cache = level.getChunkSource();
        var far = new BlockPos(-1_000_001, -11, -2_000_016);
        helper.assertTrue(cache.getChunkNow(far.getX() >> 4, far.getZ() >> 4) == null, "search starts unloaded");
        int before = cache.getLoadedChunksCount();
        for (var target : LoadedOreSearch.Target.values()) {
            helper.assertTrue(LoadedOreSearch.find(level, far, target, 256) == null, "unloaded " + target);
        }
        helper.assertTrue(cache.getLoadedChunksCount() == before
                && cache.getChunkNow(far.getX() >> 4, far.getZ() >> 4) == null, "no synchronous generation");
        helper.succeed();
    }
}
