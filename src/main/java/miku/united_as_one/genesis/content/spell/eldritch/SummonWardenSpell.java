package miku.united_as_one.genesis.content.spell.eldritch;

import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.entity.EntityRegistry;
import miku.united_as_one.genesis.content.entity.summon.warden.SummonedWardenEntity;
import miku.united_as_one.genesis.content.spell.summon.PairedSummonSpell;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

@AutoSpellConfig
public final class SummonWardenSpell extends PairedSummonSpell<SummonedWardenEntity> {
    private static final ResourceLocation ID = Genesis.id("summon_warden");
    private static final DefaultConfig CONFIG = new DefaultConfig()
            .setMinRarity(SpellRarity.LEGENDARY)
            .setSchoolResource(SchoolRegistry.ELDRITCH_RESOURCE)
            .setMaxLevel(1)
            .setCooldownSeconds(240)
            .build();

    public SummonWardenSpell() {
        super(20 * 120);
        manaCostPerLevel = 100;
        baseSpellPower = 10;
        spellPowerPerLevel = 10;
        castTime = 60;
        baseManaCost = 300;
    }

    @Override
    public ResourceLocation getSpellResource() {
        return ID;
    }

    @Override
    public DefaultConfig getDefaultConfig() {
        return CONFIG;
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
