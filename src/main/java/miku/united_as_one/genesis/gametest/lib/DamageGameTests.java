package miku.united_as_one.genesis.gametest.lib;

import miku.bai_ze_li.genesis.api.damage.GenesisDamageApi;
import miku.bai_ze_li.genesis.api.damage.GenesisDamagePolicy;
import miku.bai_ze_li.genesis.api.damage.GenesisDamageTypeTags;
import miku.united_as_one.genesis.Genesis;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DamageGameTests {
    private static DamageSource source(GameTestHelper helper) {
        return new DamageSource(helper.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(DamageTypes.MOB_ATTACK));
    }

    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void damageFlagsAndLocks(GameTestHelper helper) {
        var target = helper.spawn(EntityType.COW, 1, 1, 1);
        var ordinary = source(helper);
        var armorOnly = source(helper);
        var special = source(helper);
        var attack = new LivingAttackEvent(target, special, 5);
        GenesisDamageApi.applyPolicy(attack, ordinary, GenesisDamagePolicy.NONE);
        GenesisDamageApi.bypassArmor(armorOnly);
        GenesisDamageApi.makeTrueDamage(attack, special);
        attack.setCanceled(true);
        helper.assertTrue(!attack.isCanceled() && !ordinary.is(GenesisDamageTypeTags.BYPASSES_ALL)
                && !special.is(DamageTypeTags.IS_FIRE), "isolated source and unrelated tag");
        for (var tag : List.of(DamageTypeTags.BYPASSES_ARMOR, DamageTypeTags.BYPASSES_SHIELD,
                DamageTypeTags.BYPASSES_INVULNERABILITY, DamageTypeTags.BYPASSES_COOLDOWN,
                DamageTypeTags.BYPASSES_RESISTANCE, DamageTypeTags.BYPASSES_EFFECTS)) {
            helper.assertTrue(special.is(tag) && armorOnly.is(tag) == (tag == DamageTypeTags.BYPASSES_ARMOR)
                    && !ordinary.is(tag), "source flag " + tag);
        }
        var hurt = new LivingHurtEvent(target, ordinary, 5);
        hurt.setCanceled(true);
        var policy = GenesisDamagePolicy.builder().uncancelable().minimumDamageLocked().build();
        GenesisDamageApi.applyPolicy(hurt, ordinary, policy);
        helper.assertTrue(!hurt.isCanceled(), "clear previous cancellation");
        hurt.setAmount(3);
        helper.assertTrue(hurt.getAmount() == 5, "minimum applies to hurt");
        hurt.setAmount(8);
        hurt.setAmount(Float.NaN);
        hurt.setAmount(6);
        helper.assertTrue(hurt.getAmount() == 8, "raised minimum");
        GenesisDamageApi.lockMinimumDamage(hurt, false);
        GenesisDamageApi.setUncancelable(hurt, false);
        hurt.setAmount(1);
        hurt.setCanceled(true);
        helper.assertTrue(hurt.isCanceled() && hurt.getAmount() == 1, "unlock");

        var finalHit = new LivingDamageEvent(target, special, 4);
        finalHit.setCanceled(true);
        MinecraftForge.EVENT_BUS.post(finalHit);
        finalHit.setAmount(2);
        finalHit.setCanceled(true);
        helper.assertTrue(!finalHit.isCanceled() && finalHit.getAmount() == 4, "protect final damage");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void attackThroughDeath(GameTestHelper helper) {
        var target = helper.spawn(EntityType.COW, 1, 1, 1);
        target.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
        target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 4));
        var listener = new Interference(target);
        MinecraftForge.EVENT_BUS.register(listener);
        try {
            float start = target.getHealth();
            target.hurt(source(helper), 3);
            helper.assertTrue(target.getHealth() == start, "ordinary attack remains cancelable");
            var special = source(helper);
            GenesisDamageApi.bypassAll(special);
            target.hurt(special, 3);
            helper.assertTrue(target.getHealth() == start - 3 && listener.hurt && listener.damage,
                    "true damage through armor, resistance and later handlers");
            target.hurt(special, start);
            helper.assertTrue(listener.death && target.getHealth() == 0 && target.isDeadOrDying(),
                    "cooldown bypass and late death check");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
        helper.succeed();
    }

    public static final class Interference {
        private final LivingEntity target;
        private boolean hurt, damage, death;

        Interference(LivingEntity target) {
            this.target = target;
        }

        @SubscribeEvent
        public void attack(LivingAttackEvent event) {
            if (event.getEntity() == target) event.setCanceled(true);
        }

        @SubscribeEvent
        public void hurt(LivingHurtEvent event) {
            if (event.getEntity() != target) return;
            hurt = true;
            event.setCanceled(true);
            event.setAmount(0);
        }

        @SubscribeEvent
        public void damage(LivingDamageEvent event) {
            if (event.getEntity() != target) return;
            damage = true;
            event.setAmount(0);
            event.setCanceled(true);
        }

        @SubscribeEvent
        public void death(LivingDeathEvent event) {
            if (event.getEntity() != target) return;
            death = true;
            event.setCanceled(true);
            target.setHealth(3);
        }
    }
}
