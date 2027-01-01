package miku.united_as_one.genesis.gametest.item;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.item.ItemRegistry;
import miku.united_as_one.genesis.content.item.curios.LaoWang237Curio;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CurioGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void seededPigDrops(GameTestHelper helper) {
        var pig = helper.spawn(EntityType.PIG, 0, 1, 0);
        var drops = new ArrayList<ItemEntity>();
        var event = new LivingDropsEvent(pig, pig.damageSources().generic(), drops, 3, true);
        long seed = 237L;
        var reference = RandomSource.create(seed);
        pig.getRandom().setSeed(seed);
        int hits = 0;
        for (int i = 0; i < 4096; i++) {
            drops.clear();
            boolean expectedDrop = reference.nextFloat() < 0.02F;
            LaoWang237Curio.onDrops(event);
            helper.assertTrue(drops.size() == (expectedDrop ? 1 : 0), "pig drop threshold");
            if (expectedDrop) {
                helper.assertTrue(drops.get(0).getItem().is(ItemRegistry.LAO_WANG_237.get()), "pig drop item");
                hits++;
            }
        }
        helper.assertTrue(hits > 0 && hits < 4096, "both outcomes exercised");
        pig.discard();
        helper.succeed();
    }

    private CurioGameTests() {
    }
}
