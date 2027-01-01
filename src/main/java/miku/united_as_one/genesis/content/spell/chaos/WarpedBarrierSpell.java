package miku.united_as_one.genesis.content.spell.chaos;

import io.redspace.ironsspellbooks.api.config.IronConfigParameters;
import io.redspace.ironsspellbooks.api.config.SpellConfigManager;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.effect.chaos.WarpedBarrierEffect;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

@AutoSpellConfig
public class WarpedBarrierSpell extends ChaosBaseSpell {
    public static final String ID = "warped_barrier";

    public WarpedBarrierSpell() {
        super(ID, SpellRarity.COMMON, 3, 80);
        this.manaCostPerLevel = 20;
        this.baseSpellPower = 150;
        this.spellPowerPerLevel = 10;
        this.castTime = 0;
        this.baseManaCost = 100;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui." + Genesis.MOD_ID + ".health_cost_percent", 90, 1),
                Component.translatable("ui." + Genesis.MOD_ID + ".health_conversion_efficiency", Utils.stringTruncation(getSpellPower(spellLevel, caster), 1)),
                Component.translatable("ui.irons_spellbooks.effect_length", Utils.timeFromTicks(getEffectDuration(spellLevel, caster), 1), 1)
        );
    }

    @Override
    public CastType getCastType() {
        return CastType.INSTANT;
    }

    private double getConvertPercent(int spellLevel, LivingEntity caster) {
        return getSpellPower(spellLevel, caster) / 100;
    }

    private long getEffectDuration(int spellLevel, LivingEntity caster) {
        int baseDuration = spellLevel <= 1 ? 30 : spellLevel == 2 ? 40 : 45;

        double entitySpellPowerModifier = 1.0D;
        double entitySchoolPowerModifier = 1.0D;
        double configPowerModifier = 1.0D;

        if (caster != null) {
            entitySpellPowerModifier = caster.getAttributeValue(AttributeRegistry.SPELL_POWER.get());
            entitySchoolPowerModifier = this.getSchoolType().getPowerFor(caster);
            configPowerModifier = SpellConfigManager.getSpellConfigValue(this, IronConfigParameters.POWER_MULTIPLIER).floatValue();
        }
        return (baseDuration + Math.round((entitySpellPowerModifier + entitySchoolPowerModifier + configPowerModifier - 3) * 10)) * 20;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (!level.isClientSide) {
            WarpedBarrierEffect.convertHealth(entity, (int) getEffectDuration(spellLevel, entity),
                    getConvertPercent(spellLevel, entity));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
