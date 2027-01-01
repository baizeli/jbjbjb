package miku.united_as_one.genesis.content.spell.fire;

import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.entity.spells.fiery_dagger.FieryDaggerEntity;
import miku.united_as_one.genesis.content.spell.dagger.DaggerVolleySpell;

@AutoSpellConfig
public final class BlazingBladeBarrageSpell extends DaggerVolleySpell {
    public static final String ID = "blazing_blade_barrage";

    public BlazingBladeBarrageSpell() {
        super(ID, SchoolRegistry.FIRE_RESOURCE, SpellRarity.UNCOMMON, 50, 100, FieryDaggerEntity::new);
    }
}
