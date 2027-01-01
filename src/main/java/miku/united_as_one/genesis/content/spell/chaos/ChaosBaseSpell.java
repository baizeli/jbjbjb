package miku.united_as_one.genesis.content.spell.chaos;

import io.redspace.ironsspellbooks.api.spells.SchoolType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import miku.united_as_one.genesis.content.spell.GenesisSpell;
import miku.united_as_one.genesis.content.spell.school.SpellSchoolRegistry;

public abstract class ChaosBaseSpell extends GenesisSpell {
    protected ChaosBaseSpell(String id, SpellRarity minimum, int maxLevel, double cooldownSeconds) {
        super(id, SpellSchoolRegistry.CHAOS_RESOURCE, minimum, maxLevel, cooldownSeconds);
    }

    @Override
    public final SchoolType getSchoolType() {
        return SpellSchoolRegistry.CHAOS.get();
    }
}
