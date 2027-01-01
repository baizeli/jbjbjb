package miku.bai_ze_li.genesis.internal.damage;

import miku.bai_ze_li.genesis.GenesisLib;
import miku.bai_ze_li.genesis.api.damage.GenesisDamageApi;
import miku.bai_ze_li.genesis.api.damage.GenesisDamageTypeTags;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Read live tags at each stage. Never convert a reloadable tag to a permanent source flag. */
@Mod.EventBusSubscriber(modid = GenesisLib.MODID)
public final class DamageEventHandler {
    private DamageEventHandler() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getSource().is(GenesisDamageTypeTags.BYPASSES_ALL)) GenesisDamageApi.setUncancelable(event, true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getSource().is(GenesisDamageTypeTags.BYPASSES_ALL)) protect(event);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void onLivingDamage(LivingDamageEvent event) {
        if (event.getSource().is(GenesisDamageTypeTags.BYPASSES_ALL)) protect(event);
    }

    private static void protect(LivingEvent event) {
        GenesisDamageApi.setUncancelable(event, true);
        GenesisDamageApi.lockMinimumDamage(event, true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getSource().is(GenesisDamageTypeTags.BYPASSES_ALL)) GenesisDamageApi.forceDeath(event);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void verifyDeath(LivingDeathEvent event) {
        // Another listener can restore health directly even if the event can't be cancelled.
        if (event.getSource().is(GenesisDamageTypeTags.BYPASSES_ALL)) GenesisDamageApi.forceDeath(event);
    }
}
