package miku.bai_ze_li.genesis.api.damage;

import miku.bai_ze_li.genesis.internal.access.GenesisDamageSourceAccess;
import miku.bai_ze_li.genesis.internal.access.GenesisLivingEventAccess;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;

/** Explicit bypass flags belong to the source instance. Use a fresh source for a single special hit. */
public final class GenesisDamageApi {
    private GenesisDamageApi() {
    }

    public static void applyPolicy(LivingEvent event, DamageSource source, GenesisDamagePolicy policy) {
        if (policy == null || policy == GenesisDamagePolicy.NONE) return;
        if (policy.has(GenesisDamageFlag.BYPASS_ALL)) bypassAll(source);
        else if (policy.has(GenesisDamageFlag.BYPASS_ARMOR)) bypassArmor(source);

        if (policy.has(GenesisDamageFlag.UNCANCELABLE)) setUncancelable(event, true);
        if (policy.has(GenesisDamageFlag.MINIMUM_DAMAGE_LOCKED)) lockMinimumDamage(event, true);
        if (policy.has(GenesisDamageFlag.FORCE_DEATH) && event instanceof LivingDeathEvent death) forceDeath(death);
    }

    public static void makeTrueDamage(LivingEvent event, DamageSource source) {
        bypassAll(source);
        setUncancelable(event, true);
        lockMinimumDamage(event, true);
    }

    public static void bypassAll(DamageSource source) {
        if (source instanceof GenesisDamageSourceAccess access) access.genesis$setBypassAll(true);
    }

    public static void bypassArmor(DamageSource source) {
        if (source instanceof GenesisDamageSourceAccess access) access.genesis$setBypassArmor(true);
    }

    public static void setUncancelable(LivingEvent event, boolean value) {
        if (event instanceof GenesisLivingEventAccess access) access.genesis$setUncancelable(value);
    }

    /** While locked, later handlers may raise the amount but cannot lower it again. */
    public static void lockMinimumDamage(LivingEvent event, boolean value) {
        if (event instanceof GenesisLivingEventAccess access) access.genesis$setMinimumDamageLocked(value);
    }

    public static void forceDeath(LivingDeathEvent event) {
        setUncancelable(event, true);
        if (event.getEntity().getHealth() != 0) event.getEntity().setHealth(0);
    }
}
