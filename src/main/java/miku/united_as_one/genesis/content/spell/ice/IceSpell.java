package miku.united_as_one.genesis.content.spell.ice;

import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.damage.DamageSources;
import miku.united_as_one.genesis.content.spell.GenesisSpell;
import net.minecraft.world.entity.LivingEntity;

abstract class IceSpell extends GenesisSpell {
    IceSpell(String id, int maxLevel, int cooldown) {
        super(id, SchoolRegistry.ICE_RESOURCE, SpellRarity.LEGENDARY, maxLevel, cooldown);
    }

    @Override
    public final CastType getCastType() {
        return CastType.LONG;
    }

    @Override
    public final AnimationHolder getCastStartAnimation() {
        return SpellAnimations.CHARGE_ANIMATION;
    }

    static boolean canAffect(LivingEntity caster, LivingEntity target) {
        return target != caster && target.isAlive() && !target.isSpectator()
                && !target.isAlliedTo(caster) && !caster.isAlliedTo(target)
                && !DamageSources.isFriendlyFireBetween(caster, target);
    }
}
