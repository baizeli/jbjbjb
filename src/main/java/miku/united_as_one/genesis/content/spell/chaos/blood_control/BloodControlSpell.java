package miku.united_as_one.genesis.content.spell.chaos.blood_control;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import miku.united_as_one.genesis.content.spell.chaos.ChaosBaseSpell;
import miku.united_as_one.genesis.content.spell.rarity.InnateRarity;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

@AutoSpellConfig
public final class BloodControlSpell extends ChaosBaseSpell {
    private static final float HEALTH_COST_PERCENT = 0.07F;
    public static final String ID = "blood_control";

    public BloodControlSpell() {
        super(ID, SpellRarity.COMMON, 6, 5);
        this.baseManaCost = 30;
        this.manaCostPerLevel = 15;
        this.baseSpellPower = 5;
        this.spellPowerPerLevel = 2;
        this.castTime = 10;
    }

    @Override
    public CastType getCastType() {
        return CastType.LONG;
    }

    @Override
    public SpellRarity getRarity(int spellLevel) {
        if (spellLevel >= 6) return InnateRarity.get();
        if (spellLevel == 5) return SpellRarity.LEGENDARY;
        return super.getRarity(spellLevel);
    }

    @Override
    public int getMinLevelForRarity(SpellRarity rarity) {
        return InnateRarity.is(rarity) ? 6 : super.getMinLevelForRarity(rarity);
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
            Component.translatable(
                "ui.irons_spellbooks.damage",
                Utils.stringTruncation(getDamage(spellLevel, caster), 1)
            ),
            Component.translatable(
                "ui.genius_genesis.health_cost",
                Utils.stringTruncation(HEALTH_COST_PERCENT * 100.0F, 1)
            )
        );
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.of(SoundRegistry.FLAMING_STRIKE_UPSWING.get());
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundRegistry.FLAMING_STRIKE_SWING.get());
    }

    @Override
    public boolean canBeInterrupted(net.minecraft.world.entity.player.Player player) {
        return false;
    }

    @Override
    public int getEffectiveCastTime(int spellLevel, LivingEntity entity) {
        return getCastTime(spellLevel);
    }

    @Override
    public AnimationHolder getCastStartAnimation() {
        return SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION;
    }

    @Override
    public AnimationHolder getCastFinishAnimation() {
        return AnimationHolder.pass();
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (!level.isClientSide) {
            entity.hurt(entity.damageSources().genericKill(), entity.getMaxHealth() * HEALTH_COST_PERCENT);
            BloodSlash.spawn(level, entity, getDamage(spellLevel, entity), getSpellResource());
        }

        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    private float getDamage(int spellLevel, LivingEntity caster) {
        if (caster == null) return getSpellPower(spellLevel, null);
        return getSpellPower(spellLevel, caster)
                + Utils.getWeaponDamage(caster, MobType.UNDEFINED)
                + EnchantmentHelper.getFireAspect(caster);
    }
}
