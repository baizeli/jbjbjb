package miku.united_as_one.genesis.content.spell.celestial_source;

import io.redspace.ironsspellbooks.api.spells.SchoolType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import miku.united_as_one.genesis.content.spell.GenesisSpell;
import miku.united_as_one.genesis.content.spell.school.SpellSchoolRegistry;

public abstract class CelestialSourceBaseSpell extends GenesisSpell {
    protected CelestialSourceBaseSpell(String id, SpellRarity minimum, int maxLevel, double cooldownSeconds) {
        super(id, SpellSchoolRegistry.CELESTIAL_SOURCE_RESOURCE, minimum, maxLevel, cooldownSeconds);
    }

    @Override
    public final SchoolType getSchoolType() {
        return SpellSchoolRegistry.CELESTIAL_SOURCE.get();
    }
}
