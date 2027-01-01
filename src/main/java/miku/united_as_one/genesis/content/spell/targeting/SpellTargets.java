package miku.united_as_one.genesis.content.spell.targeting;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.TargetEntityCastData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

public final class SpellTargets {
    private SpellTargets() {
    }

    public static boolean select(Level level, LivingEntity caster, MagicData data, AbstractSpell spell, float range) {
        return Utils.preCastTargetHelper(level, caster, data, spell, (int) Math.ceil(range), 0.1F);
    }

    /** Recheck the original target, never a replacement chosen at the end of the cast. */
    @Nullable
    public static LivingEntity resolve(ServerLevel level, LivingEntity caster, MagicData data, float range) {
        if (!(data.getAdditionalCastData() instanceof TargetEntityCastData selection)) return null;
        var id = selection.getTargetUUID();
        if (id == null || !(level.getEntity(id) instanceof LivingEntity target)
                || target == caster || !target.isAlive()) return null;
        return range >= 0 && caster.distanceToSqr(target) <= (double) range * range ? target : null;
    }
}
