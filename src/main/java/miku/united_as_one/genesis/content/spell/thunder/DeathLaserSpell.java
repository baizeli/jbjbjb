package miku.united_as_one.genesis.content.spell.thunder;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.api.util.Utils;
import miku.united_as_one.genesis.content.entity.EntityRegistry;
import miku.united_as_one.genesis.content.spell.GenesisSpell;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

@AutoSpellConfig
public class DeathLaserSpell extends GenesisSpell {
    public static final String ID = "death_laser";

    public DeathLaserSpell() {
        super(ID, SchoolRegistry.LIGHTNING_RESOURCE, SpellRarity.LEGENDARY, 3, 16);
        this.manaCostPerLevel = 25;
        this.baseSpellPower = 5;
        this.spellPowerPerLevel = 2;
        this.castTime = 20 * 4;
        this.baseManaCost = 50;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable(
                        "ui.irons_spellbooks.damage", Utils.stringTruncation(getDamage(spellLevel, caster), 1)
                ),
                Component.translatable("ui.irons_spellbooks.radius", getLaserLength()),
                Component.translatable(
                        "ui.irons_spellbooks.duration", Utils.timeFromTicks(getDurationTicks(), 1)
                )
        );
    }

    @Override
    public CastType getCastType() {
        return CastType.LONG;
    }

    @Override
    public AnimationHolder getCastStartAnimation() {
        return SpellAnimations.CHARGE_ANIMATION;
    }

    @Override
    public AnimationHolder getCastFinishAnimation() {
        return SpellAnimations.FINISH_ANIMATION;
    }

    private float getDamage(int spellLevel, LivingEntity caster) {
        return getSpellPower(spellLevel, caster);
    }

    private int getDurationTicks() {
        return 20 * 4;
    }

    private int getLaserLength() {
        return 20;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (!level.isClientSide()) {
            var deathLaser = EntityRegistry.DEATH_LASER.get().create(level);

            if (deathLaser != null) {
                deathLaser.setCaster(entity);
                deathLaser.setDuration(getDurationTicks());
                deathLaser.setFollowPlayer(true);
                deathLaser.setCustomDamage(getDamage(spellLevel, entity));
                deathLaser.setLaserLength(getLaserLength());
                deathLaser.setRenderStart(true);
                deathLaser.setRenderEnd(true);
                level.addFreshEntity(deathLaser);
            }
        }

        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}