package miku.united_as_one.genesis.gametest.spell;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.spell.SpellRegistry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ShatterFistGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void releaseAndImpact(GameTestHelper helper) {
        var level = helper.getLevel();
        var caster = helper.spawn(EntityType.VINDICATOR, 0, 44, 0);
        var victim = helper.spawn(EntityType.COW, 0, 44, 3);
        var outside = helper.spawn(EntityType.COW, 0, 44, 5);
        for (var mob : java.util.List.of(caster, victim, outside)) {
            mob.setPos(mob.getX(), level.getMaxBuildHeight() - 12, mob.getZ());
            mob.setNoAi(true);
            mob.setNoGravity(true);
            mob.setDeltaMovement(Vec3.ZERO);
        }
        var spell = SpellRegistry.SHATTER_FIST.get();
        spell.onCast(level, 1, caster, CastSource.MOB, new MagicData());
        helper.runAfterDelay(27, () -> {
            helper.assertTrue(caster.getDeltaMovement().horizontalDistanceSqr() < 1.0E-6, "charged too early");
            caster.setYRot(0);
            caster.setXRot(-90); // Exercise horizontal yaw fallback.
            victim.setPos(caster.position().add(0, 0, 0.95));
            helper.assertTrue(victim.getHealth() == victim.getMaxHealth(), "pre-release health " + victim.getHealth() + " last " + victim.getLastDamageSource());
        });
        helper.runAfterDelay(28, () -> {
            helper.assertTrue(victim.getHealth() < victim.getMaxHealth(), "nearby target on release tick hp " + victim.getHealth() + " velocity " + caster.getDeltaMovement());
            helper.assertTrue(outside.getHealth() == outside.getMaxHealth(), "outside three-block impact");
            helper.assertTrue(caster.getDeltaMovement().horizontalDistanceSqr() < 1.0E-6, "stop at impact");
            victim.discard();
            outside.discard();
            caster.discard();
            helper.succeed();
        });
    }

    private ShatterFistGameTests() {
    }
}
