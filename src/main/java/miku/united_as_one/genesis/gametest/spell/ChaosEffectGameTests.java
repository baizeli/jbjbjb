package miku.united_as_one.genesis.gametest.spell;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.effect.EffectRegistry;
import miku.united_as_one.genesis.content.effect.chaos.WarpedBarrierEffect;
import miku.united_as_one.genesis.content.spell.SpellRegistry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static miku.united_as_one.genesis.content.effect.chaos.BloodFrenzyEvents.onHurt;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ChaosEffectGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void shieldAndMultipliers(GameTestHelper helper) {
        var caster = EntityType.COW.create(helper.getLevel());
        var other = EntityType.COW.create(helper.getLevel());
        caster.setAbsorptionAmount(3);
        WarpedBarrierEffect.convertHealth(caster, 600, 1.5);
        check(helper, caster.getHealth(), 1, "health cost");
        check(helper, caster.getAbsorptionAmount(), 16.5F, "conversion");
        caster.setAbsorptionAmount(5);
        WarpedBarrierEffect.convertHealth(caster, 800, 1.6);
        check(helper, caster.getHealth(), 0.1F, "second health cost");
        check(helper, caster.getAbsorptionAmount(), 4.44F, "replace partially spent shield");
        caster.removeEffect(EffectRegistry.WARPED_BARRIER.get());
        check(helper, caster.getAbsorptionAmount(), 3, "pre-existing absorption");
        helper.assertTrue(!caster.getPersistentData().contains(Genesis.MOD_ID + ":shield_amount"), "shield NBT");

        var frenzy = EffectRegistry.BLOOD_FRENZY.get();
        caster.addEffect(new MobEffectInstance(frenzy, 50));
        damage(helper, caster, other, 8);
        damage(helper, other, caster, 2);
        other.addEffect(new MobEffectInstance(frenzy, 50));
        damage(helper, other, caster, 4);
        other.setDeltaMovement(0, 0.37, 0);
        EffectRegistry.CONFUSION.get().applyEffectTick(other, 0);
        var motion = other.getDeltaMovement();
        helper.assertTrue(Math.abs(motion.x) <= 0.25 && Math.abs(motion.z) <= 0.25 && motion.y == 0.37,
                "confusion must only randomize horizontal speed");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void worldTimeCadence(GameTestHelper helper) {
        var heal = EntityType.COW.create(helper.getLevel());
        var drain = EntityType.COW.create(helper.getLevel());
        heal.setHealth(2);
        // Off-world subjects let us isolate exactly twenty consecutive effect applications.
        for (int i = 1; i <= 20; i++) {
            int tick = i;
            helper.runAfterDelay(i, () -> {
                float before = heal.getHealth();
                boolean pulse = helper.getLevel().getGameTime() % 20 == 0;
                EffectRegistry.BLOOD_FRENZY.get().applyEffectTick(heal, 2);
                EffectRegistry.SIPHON.get().applyEffectTick(drain, 4);
                check(helper, heal.getHealth(), before + (pulse ? 3 : 0), "heal pulse");
                if (tick == 20) {
                    check(helper, heal.getHealth(), 5, "heal once");
                    check(helper, drain.getHealth(), 9.8F, "drain two percent once");
                    helper.succeed();
                }
            });
        }
    }

    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void tooltipCostsMatchActualEffects(GameTestHelper helper) {
        var caster = EntityType.COW.create(helper.getLevel());
        for (int rank : new int[]{1, 3}) {
            var frenzy = SpellRegistry.BLOOD_FRENZY_SPELL.get().getUniqueInfo(rank, caster).get(0);
            helper.assertTrue(frenzy.getContents() instanceof TranslatableContents text
                    && text.getKey().equals("ui.genius_genesis.damage_multiplier")
                    && text.getArgs()[0].equals(200), "double damage at rank " + rank);
        }
        for (int rank : new int[]{1, 5}) {
            var siphon = SpellRegistry.SIPHON_SPELL.get().getUniqueInfo(rank, caster).get(0);
            helper.assertTrue(siphon.getContents() instanceof TranslatableContents text
                    && text.getKey().equals("ui.genius_genesis.siphon_cost")
                    && text.getArgs()[0].equals(2), "two percent health cost at rank " + rank);
        }
        helper.succeed();
    }

    private static void damage(GameTestHelper helper, LivingEntity source, LivingEntity target, float expected) {
        var event = new LivingHurtEvent(target, source.damageSources().mobAttack(source), 4);
        onHurt(event);
        check(helper, event.getAmount(), expected, "frenzy multiplier");
    }

    private static void check(GameTestHelper helper, float actual, float expected, String message) {
        helper.assertTrue(Math.abs(actual - expected) < 1.0E-4F, message + " expected " + expected + " got " + actual);
    }

    private ChaosEffectGameTests() {
    }
}
