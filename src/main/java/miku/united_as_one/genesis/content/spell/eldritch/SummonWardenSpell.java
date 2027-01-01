package miku.united_as_one.genesis.content.spell.eldritch;

import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import miku.united_as_one.genesis.content.entity.EntityRegistry;
import miku.united_as_one.genesis.content.entity.summon.warden.SummonedWardenEntity;
import miku.united_as_one.genesis.content.spell.summon.PairedSummonSpell;
import net.minecraft.world.entity.EntityType;

@AutoSpellConfig
public final class SummonWardenSpell extends PairedSummonSpell<SummonedWardenEntity> {
    public static final String ID = "summon_warden";

    public SummonWardenSpell() {
        super(ID, SchoolRegistry.ELDRITCH_RESOURCE, 1, 240, 20 * 120);
        manaCostPerLevel = 100;
        baseSpellPower = 10;
        spellPowerPerLevel = 10;
        castTime = 60;
        baseManaCost = 300;
    }

    @Override
    protected EntityType<SummonedWardenEntity> summonType() {
        return EntityRegistry.SUMMONED_WARDEN.get();
    }

    @Override
    protected float health(int level) {
        return 100 + (level - 1) * 20;
    }

    @Override
    protected float damage(int level) {
        return 20 + (level - 1) * 5;
    }

    @Override
    protected void prepare(SummonedWardenEntity warden, int level) {
        warden.startEmerging();
    }
}
