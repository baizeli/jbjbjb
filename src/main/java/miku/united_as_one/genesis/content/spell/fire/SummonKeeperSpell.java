package miku.united_as_one.genesis.content.spell.fire;

import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import io.redspace.ironsspellbooks.registries.ParticleRegistry;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.entity.EntityRegistry;
import miku.united_as_one.genesis.content.entity.summon.keeper.SummonedKeeperEntity;
import miku.united_as_one.genesis.content.spell.summon.PairedSummonSpell;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

@AutoSpellConfig
public final class SummonKeeperSpell extends PairedSummonSpell<SummonedKeeperEntity> {
    private static final ResourceLocation ID = Genesis.id("summon_keeper");
    private static final DefaultConfig CONFIG = new DefaultConfig()
            .setMinRarity(SpellRarity.LEGENDARY)
            .setSchoolResource(SchoolRegistry.FIRE_RESOURCE)
            .setMaxLevel(6)
            .setCooldownSeconds(180)
            .build();

    public SummonKeeperSpell() {
        super(20 * 90);
        manaCostPerLevel = 50;
        baseSpellPower = 10;
        spellPowerPerLevel = 10;
        castTime = 60;
        baseManaCost = 50;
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
    protected EntityType<SummonedKeeperEntity> summonType() {
        return EntityRegistry.SUMMONED_KEEPER.get();
    }

    @Override
    protected float health(int level) {
        return 10 * level;
    }

    @Override
    protected float damage(int level) {
        return 5 * level;
    }

    @Override
    protected void prepare(SummonedKeeperEntity keeper, int level) {
        boolean restored = level >= 7;
        if (restored) keeper.setIsRestored();
        var blade = restored ? ItemRegistry.LEGIONNAIRE_FLAMBERGE : ItemRegistry.KEEPER_FLAMBERGE;
        keeper.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(blade.get()));
        keeper.triggerRise();
        keeper.setIsSummoned();
    }

    @Override
    protected void onSummoned(ServerLevel level, LivingEntity caster, SummonedKeeperEntity keeper) {
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundRegistry.SOULCALLER_TOLL_SUCCESS.get(), SoundSource.PLAYERS, 6, 1);
        MagicManager.spawnParticles(level, ParticleRegistry.EMBEROUS_ASH_PARTICLE.get(),
                keeper.getX(), keeper.getY(), keeper.getZ(), 30, .3, .3, .3, .05, false);
    }
}
