package miku.united_as_one.genesis.content.spell.chaos;

import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import miku.united_as_one.genesis.content.entity.spell.blood_boss.blood_dagger.BloodDaggerEntity;
import miku.united_as_one.genesis.content.spell.dagger.DaggerVolleySpell;
import miku.united_as_one.genesis.content.spell.school.SpellSchoolRegistry;

@AutoSpellConfig
public final class GutrenderPunctureSpell extends DaggerVolleySpell {
    public static final String ID = "gutrender_puncture";

    public GutrenderPunctureSpell() {
        super(ID, SpellSchoolRegistry.CHAOS_RESOURCE, SpellRarity.COMMON, 20, 50, BloodDaggerEntity::new);
    }

    @Override
    public SchoolType getSchoolType() {
        return SpellSchoolRegistry.CHAOS.get();
    }
}
