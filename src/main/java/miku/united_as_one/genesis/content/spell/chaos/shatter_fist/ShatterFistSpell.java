package miku.united_as_one.genesis.content.spell.chaos.shatter_fist;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.api.util.Utils;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.spell.chaos.ChaosBaseSpell;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

@AutoSpellConfig
public class ShatterFistSpell extends ChaosBaseSpell {
    private static final ResourceLocation ANIMATION = Genesis.id("shatter_fist_attack");
    private static final AnimationHolder SHATTER_FIST_ANIMATION = new AnimationHolder(ANIMATION, true, true);

    public static final String ID = "shatter_fist";

    public ShatterFistSpell() {
        super(ID, SpellRarity.COMMON, 5, 15);
        this.manaCostPerLevel = 15;
        this.baseSpellPower = 5;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 30;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", getDamageText(spellLevel, caster)));
    }

    @Override
    public CastType getCastType() {
        return CastType.INSTANT;
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.of(io.redspace.ironsspellbooks.registries.SoundRegistry.SHADOW_SLASH.get());
    }

    @Override
    public AnimationHolder getCastStartAnimation() {
        return SHATTER_FIST_ANIMATION;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource castSource, MagicData playerMagicData) {
        if (level instanceof ServerLevel serverLevel) {
            ShatterFistDashes.charge(serverLevel, caster, this, spellLevel);
        }
        super.onCast(level, spellLevel, caster, castSource, playerMagicData);
    }

    float getDamage(int spellLevel, LivingEntity caster) {
        return getSpellPower(spellLevel, caster) + Utils.getWeaponDamage(caster);
    }

    private String getDamageText(int spellLevel, LivingEntity caster) {
        if (caster == null) {
            return String.valueOf(getSpellPower(spellLevel, null));
        }
        float weaponDamage = Utils.getWeaponDamage(caster);
        String weaponDamageText = weaponDamage > 0.0F
                ? " (+" + Utils.stringTruncation(weaponDamage, 1) + ")"
                : "";
        return Utils.stringTruncation(getSpellPower(spellLevel, caster) + weaponDamage, 1) + weaponDamageText;
    }
}
