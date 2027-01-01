package miku.united_as_one.genesis.gametest.spell;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.spell.chaos.reverse_plague.ReversePlagueBindings;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ReversePlagueGameTests {
    private static final String EXPIRY = "genius_genesis:remaining_time";

    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void instantEffectsFollowServerBindings(GameTestHelper helper) {
        var level = helper.getLevel();
        var links = ReversePlagueBindings.get(level);
        var unbound = helper.spawn(EntityType.COW, 0, 136, 0);
        var caster = helper.spawn(EntityType.COW, 1, 136, 0);
        var target = helper.spawn(EntityType.COW, 2, 136, 0);
        try {
            float initial = unbound.getHealth();
            harm(unbound);
            helper.assertTrue(unbound.getHealth() < initial, "vanilla harm without a binding");
            target.getPersistentData().putLong(EXPIRY, level.getGameTime() + 600);
            links.bind(caster.getUUID(), target.getUUID());
            harm(caster);
            float transferred = target.getHealth();
            helper.assertTrue(caster.getHealth() == initial && transferred == unbound.getHealth(),
                    "instant damage transferred exactly once");
            heal(target);
            helper.assertTrue(target.getHealth() == transferred, "blocked target heal");
            target.getPersistentData().putLong(EXPIRY, level.getGameTime() - 1);
            heal(target);
            helper.assertTrue(target.getHealth() > transferred, "target heal after expiry");
            harm(caster);
            helper.assertTrue(caster.getHealth() == unbound.getHealth() && links.targetOf(caster.getUUID()) == null,
                    "expired binding no longer intercepts harm");
        } finally {
            links.remove(caster.getUUID());
            unbound.discard();
            caster.discard();
            target.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void chainsCyclesAndSharedTargets(GameTestHelper helper) {
        var level = helper.getLevel();
        var links = ReversePlagueBindings.get(level);
        var a = helper.spawn(EntityType.COW, 0, 148, 0);
        var b = helper.spawn(EntityType.COW, 1, 148, 0);
        var c = helper.spawn(EntityType.COW, 2, 148, 0);
        try {
            for (LivingEntity entity : new LivingEntity[]{a, b, c}) {
                entity.getPersistentData().putLong(EXPIRY, level.getGameTime() + 600);
            }
            links.bind(a.getUUID(), b.getUUID());
            links.bind(b.getUUID(), c.getUUID());
            helper.assertTrue(!a.addEffect(new MobEffectInstance(MobEffects.POISON, 80))
                    && !a.hasEffect(MobEffects.POISON) && !b.hasEffect(MobEffects.POISON)
                    && c.hasEffect(MobEffects.POISON), "duration effect reaches only the terminal target");
            links.bind(c.getUUID(), b.getUUID());
            harm(a);
            helper.assertTrue(a.getHealth() == a.getMaxHealth() && b.getHealth() == b.getMaxHealth()
                    && c.getHealth() == c.getMaxHealth(), "cycle cannot duplicate damage");
            helper.assertTrue(!a.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40))
                    && !b.hasEffect(MobEffects.WEAKNESS) && !c.hasEffect(MobEffects.WEAKNESS),
                    "cycle cannot recursively add an effect");
            links.remove(c.getUUID());
            links.bind(a.getUUID(), c.getUUID());
            links.remove(b.getUUID());
            helper.assertTrue(!c.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40)),
                    "other caster still blocks benefit");
            links.remove(a.getUUID());
            helper.assertTrue(c.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40)),
                    "last caster removed");
        } finally {
            links.remove(a.getUUID());
            links.remove(b.getUUID());
            links.remove(c.getUUID());
            a.discard();
            b.discard();
            c.discard();
        }
        helper.succeed();
    }

    private static void harm(LivingEntity entity) {
        MobEffects.HARM.applyInstantenousEffect(null, null, entity, 0, 1.0D);
    }

    private static void heal(LivingEntity entity) {
        MobEffects.HEAL.applyInstantenousEffect(null, null, entity, 0, 1.0D);
    }
}
