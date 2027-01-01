package miku.united_as_one.genesis.content.entity.summon;

import io.redspace.ironsspellbooks.entity.mobs.IMagicSummon;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;

import javax.annotation.Nullable;
import java.util.UUID;

/** Iron's summon manager owns the relationship, including reassignment and removal. */
public interface SummonedAlly extends IMagicSummon, OwnableEntity {
    @Override
    @Nullable
    default LivingEntity getOwner() {
        return getSummoner() instanceof LivingEntity living ? living : null;
    }

    @Override
    @Nullable
    default UUID getOwnerUUID() {
        Entity owner = getSummoner();
        return owner == null ? null : owner.getUUID();
    }

    default boolean isSummonAlly(@Nullable Entity attacker) {
        if (attacker == null) return false;
        Entity owner = getSummoner();
        return owner != null && (attacker == owner
                || attacker instanceof IMagicSummon summon && summon.getSummoner() == owner);
    }

    /** The caller handles itself, its owner and species-specific exceptions first. */
    static boolean sharesSide(@Nullable Entity owner, Entity other) {
        if (other.getType() == EntityType.SLIME || other.getType() == EntityType.MAGMA_CUBE) return false;
        if (other instanceof IMagicSummon summon) return owner != null && owner == summon.getSummoner();
        if (owner != null && other.isAlliedTo(owner)) return true;
        return other instanceof Mob mob && (mob.getType().getCategory().isFriendly() || !mob.isAggressive());
    }
}
