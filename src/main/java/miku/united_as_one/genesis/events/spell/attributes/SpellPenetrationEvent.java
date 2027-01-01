package miku.united_as_one.genesis.events.spell.attributes;

import io.redspace.ironsspellbooks.api.events.SpellDamageEvent;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.spell.attribute.SpellAttributesRegistry;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

@Mod.EventBusSubscriber(modid = Genesis.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SpellPenetrationEvent {
    private SpellPenetrationEvent() {
    }

    @SubscribeEvent
    public static void onSpellDamage(SpellDamageEvent event) {
        if (!(event.getSpellDamageSource().getEntity() instanceof LivingEntity attacker)) {
            return;
        }

        float amount = (float) (event.getAmount()
                * attacker.getAttributeValue(SpellAttributesRegistry.SPELL_DAMAGE_PERCENT.get()));

        Attribute penetration = penetrationFor(event.getSpellDamageSource().spell().getSchoolType());
        if (penetration != null) {
            amount *= (float) attacker.getAttributeValue(penetration);
        }

        event.setAmount(amount);
    }

    // Only these eight schools use penetration. Other schools still receive the global multiplier.
    @Nullable
    private static Attribute penetrationFor(SchoolType school) {
        if (school == SchoolRegistry.FIRE.get()) return SpellAttributesRegistry.FIRE_SPELL_PENETRATION.get();
        if (school == SchoolRegistry.HOLY.get()) return SpellAttributesRegistry.HOLY_SPELL_PENETRATION.get();
        if (school == SchoolRegistry.ICE.get()) return SpellAttributesRegistry.ICE_SPELL_PENETRATION.get();
        if (school == SchoolRegistry.BLOOD.get()) return SpellAttributesRegistry.BLOOD_SPELL_PENETRATION.get();
        if (school == SchoolRegistry.ENDER.get()) return SpellAttributesRegistry.ENDER_SPELL_PENETRATION.get();
        if (school == SchoolRegistry.LIGHTNING.get()) return SpellAttributesRegistry.THUNDER_SPELL_PENETRATION.get();
        if (school == SchoolRegistry.NATURE.get()) return SpellAttributesRegistry.NATURE_SPELL_PENETRATION.get();
        if (school == SchoolRegistry.ELDRITCH.get()) return SpellAttributesRegistry.ELDRITCH_SPELL_PENETRATION.get();
        return null;
    }
}
