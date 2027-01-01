package miku.united_as_one.genesis.content.spell;

import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.spell.celestial_source.IFlySpell;
import miku.united_as_one.genesis.content.spell.celestial_source.MeteorSpell;
import miku.united_as_one.genesis.content.spell.chaos.AmenofuwariSpell;
import miku.united_as_one.genesis.content.spell.chaos.BloodFrenzySpell;
import miku.united_as_one.genesis.content.spell.chaos.BloodRitualSpell;
import miku.united_as_one.genesis.content.spell.chaos.ConfusionSpell;
import miku.united_as_one.genesis.content.spell.chaos.GutrenderPunctureSpell;
import miku.united_as_one.genesis.content.spell.chaos.SiphonSpell;
import miku.united_as_one.genesis.content.spell.chaos.WarpedBarrierSpell;
import miku.united_as_one.genesis.content.spell.chaos.blood_control.BloodControlSpell;
import miku.united_as_one.genesis.content.spell.chaos.blood_war.BloodWarSpell;
import miku.united_as_one.genesis.content.spell.chaos.reverse_plague.ReversePlagueSpell;
import miku.united_as_one.genesis.content.spell.chaos.shatter_fist.ShatterFistSpell;
import miku.united_as_one.genesis.content.spell.eldritch.SilentAbyssalRealmSpell;
import miku.united_as_one.genesis.content.spell.eldritch.SummonWardenSpell;
import miku.united_as_one.genesis.content.spell.evocation.IronSpell;
import miku.united_as_one.genesis.content.spell.evocation.MultiIronSpell;
import miku.united_as_one.genesis.content.spell.fire.BlazingBladeBarrageSpell;
import miku.united_as_one.genesis.content.spell.fire.SummonKeeperSpell;
import miku.united_as_one.genesis.content.spell.ice.FrostThrustArraySpell;
import miku.united_as_one.genesis.content.spell.ice.SnowBurialSpell;
import miku.united_as_one.genesis.content.spell.thunder.DeathLaserSpell;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.Collection;

import static io.redspace.ironsspellbooks.api.registry.SpellRegistry.SPELL_REGISTRY_KEY;

public final class SpellRegistry {
    private static final DeferredRegister<AbstractSpell> SPELLS =
            DeferredRegister.create(SPELL_REGISTRY_KEY, Genesis.MOD_ID);

    // 星源
    public static final RegistryObject<AbstractSpell> I_FLY = SPELLS.register(IFlySpell.ID, IFlySpell::new);
    public static final RegistryObject<AbstractSpell> METEOR = SPELLS.register(MeteorSpell.ID, MeteorSpell::new);

    // 混沌
    public static final RegistryObject<AbstractSpell> AMENOFUWARI_SPELL = SPELLS.register(AmenofuwariSpell.ID, AmenofuwariSpell::new);
    public static final RegistryObject<AbstractSpell> BLOOD_CONTROL_SPELL = SPELLS.register(BloodControlSpell.ID, BloodControlSpell::new);
    public static final RegistryObject<AbstractSpell> BLOOD_FRENZY_SPELL = SPELLS.register(BloodFrenzySpell.ID, BloodFrenzySpell::new);
    public static final RegistryObject<AbstractSpell> BLOOD_RITUAL_SPELL = SPELLS.register(BloodRitualSpell.ID, BloodRitualSpell::new);
    public static final RegistryObject<AbstractSpell> BLOOD_WAR_SPELL = SPELLS.register(BloodWarSpell.ID, BloodWarSpell::new);
    public static final RegistryObject<AbstractSpell> CONFUSION_SPELL = SPELLS.register(ConfusionSpell.ID, ConfusionSpell::new);
    public static final RegistryObject<AbstractSpell> GUTRENDER_PUNCTURE = SPELLS.register(GutrenderPunctureSpell.ID, GutrenderPunctureSpell::new);
    public static final RegistryObject<AbstractSpell> REVERSE_PLAGUE_SPELL = SPELLS.register(ReversePlagueSpell.ID, ReversePlagueSpell::new);
    public static final RegistryObject<AbstractSpell> SHATTER_FIST = SPELLS.register(ShatterFistSpell.ID, ShatterFistSpell::new);
    public static final RegistryObject<AbstractSpell> SIPHON_SPELL = SPELLS.register(SiphonSpell.ID, SiphonSpell::new);
    public static final RegistryObject<AbstractSpell> WARPED_BARRIER_SPELL = SPELLS.register(WarpedBarrierSpell.ID, WarpedBarrierSpell::new);

    // 邪术
    public static final RegistryObject<AbstractSpell> SILENT_ABYSSAL_REALM = SPELLS.register(SilentAbyssalRealmSpell.ID, SilentAbyssalRealmSpell::new);

    // 雷霆
    public static final RegistryObject<AbstractSpell> THUNDER_LASER_SPELL = SPELLS.register(DeathLaserSpell.ID, DeathLaserSpell::new);

    public static final RegistryObject<AbstractSpell> BLAZING_BLADE_BARRAGE = SPELLS.register(BlazingBladeBarrageSpell.ID, BlazingBladeBarrageSpell::new);
    public static final RegistryObject<AbstractSpell> SUMMON_KEEPER = SPELLS.register(SummonKeeperSpell.ID, SummonKeeperSpell::new);
    public static final RegistryObject<AbstractSpell> FROST_THRUST_ARRAY = SPELLS.register(FrostThrustArraySpell.ID, FrostThrustArraySpell::new);
    public static final RegistryObject<AbstractSpell> SNOW_BURIAL = SPELLS.register(SnowBurialSpell.ID, SnowBurialSpell::new);
    public static final RegistryObject<AbstractSpell> IRON_SPELL = SPELLS.register(IronSpell.ID, IronSpell::new);
    public static final RegistryObject<AbstractSpell> MULTI_IRON_SPELL = SPELLS.register(MultiIronSpell.ID, MultiIronSpell::new);
    public static final RegistryObject<AbstractSpell> SUMMON_WARDEN = SPELLS.register(SummonWardenSpell.ID, SummonWardenSpell::new);

    private SpellRegistry() {
    }

    public static Collection<RegistryObject<AbstractSpell>> entries() {
        return SPELLS.getEntries();
    }

    public static void register(IEventBus modBus) {
        SPELLS.register(modBus);
    }
}
