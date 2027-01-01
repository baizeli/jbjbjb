package miku.united_as_one.genesis.gametest.entity;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.entity.summon.keeper.SummonedKeeperEntity;
import miku.united_as_one.genesis.content.spell.SpellRegistry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SummonedKeeperGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void levelsAlliesAndCancellation(GameTestHelper helper) {
        var owner = helper.spawn(EntityType.COW, 1, 1, 1);
        var level = helper.getLevel();
        var spell = SpellRegistry.SUMMON_KEEPER.get();
        // Level 7 can be reached by external bonuses above the default level cap.
        for (int rank : new int[]{1, 6, 7}) {
            var magic = new MagicData();
            spell.onCast(level, rank, owner, CastSource.MOB, magic);
            spell.onCast(level, rank, owner, CastSource.MOB, magic);
            var summons = SummonManager.getSummons(owner);
            helper.assertTrue(summons.size() == 2, "one pair per active recast at level " + rank);
            var iterator = summons.iterator();
            var first = (SummonedKeeperEntity) level.getEntity(iterator.next());
            var second = (SummonedKeeperEntity) level.getEntity(iterator.next());
            helper.assertTrue(first.getOwner() == owner && first.isSummoned() && first.isRising(), "spawn state");
            helper.assertTrue(first.getMaxHealth() == 10 * rank && first.getHealth() == first.getMaxHealth(), "health");
            helper.assertTrue(first.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) == 5 * rank, "damage");
            helper.assertTrue(first.isRestored() == (rank >= 7), "restored flag");
            helper.assertTrue(first.getMainHandItem().is(rank >= 7
                    ? ItemRegistry.LEGIONNAIRE_FLAMBERGE.get() : ItemRegistry.KEEPER_FLAMBERGE.get()), "weapon");
            helper.assertTrue(first.isAlliedTo(owner) && first.isAlliedTo(second), "ally checks");
            helper.assertTrue(!first.hurt(owner.damageSources().mobAttack(owner), 2), "owner damage");
            helper.assertTrue(!first.hurt(second.damageSources().mobAttack(second), 2), "summon friendly fire");
            first.onUnSummon();
            first.onUnSummon();
            second.onUnSummon();
            helper.assertTrue(first.isRemoved() && second.isRemoved(), "immediate cancel");
            helper.assertTrue(SummonManager.getSummons(owner).isEmpty(), "stale owner records");
        }
        owner.discard();
        helper.succeed();
    }

    private SummonedKeeperGameTests() {
    }
}
