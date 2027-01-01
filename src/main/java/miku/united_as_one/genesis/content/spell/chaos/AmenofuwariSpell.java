package miku.united_as_one.genesis.content.spell.chaos;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import miku.united_as_one.genesis.content.spell.targeting.SpellTargets;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

@AutoSpellConfig
public class AmenofuwariSpell extends ChaosBaseSpell {
    public static final String ID = "amenofuwari";

    public AmenofuwariSpell() {
        super(ID, SpellRarity.COMMON, 3, 15);
        this.baseManaCost = 50;
        this.manaCostPerLevel = 50;
        this.baseSpellPower = 50;
        this.spellPowerPerLevel = 10;
        this.castTime = 60;
    }

    @Override
    public CastType getCastType() {
        return CastType.LONG;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
            Component.translatable(
                "ui.irons_spellbooks.distance",
                Utils.stringTruncation(getDistance(spellLevel, caster), 1)
            )
        );
    }

    private float getDistance(int spellLevel, LivingEntity caster) {
        return getSpellPower(spellLevel, caster);
    }

    @Override
    public int getCastTime(int spellLevel) {
        return Math.max(20, 60 - (spellLevel - 1) * 20);
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        return SpellTargets.select(level, entity, playerMagicData, this, getDistance(spellLevel, entity));
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (level instanceof ServerLevel server) {
            LivingEntity targetEntity = SpellTargets.resolve(server, entity, playerMagicData, getDistance(spellLevel, entity));
            if (targetEntity != null) {
                Vec3 casterPos = entity.position();
                Vec3 targetPos = targetEntity.position();

                entity.teleportTo(targetPos.x, targetPos.y, targetPos.z);
                targetEntity.teleportTo(casterPos.x, casterPos.y, casterPos.z);
            }
        }

        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}