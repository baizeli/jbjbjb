package miku.united_as_one.genesis.content.entity.summon.keeper;

import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.entity.mobs.IMagicSummon;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.level.entity.EntityTypeTest;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.function.Predicate;

/** Last resort after the owner's combat history, current target and the keeper's own attacker. */
final class KeeperGuardGoal extends TargetGoal {
    private static final EntityTypeTest<Entity, Mob> MOBS = EntityTypeTest.forClass(Mob.class);
    private static final Predicate<Mob> HAS_TARGET = candidate -> candidate.isAlive() && candidate.getTarget() != null;
    private final SummonedKeeperEntity keeper;
    private final ArrayList<Mob> candidates = new ArrayList<>();

    KeeperGuardGoal(SummonedKeeperEntity keeper) {
        super(keeper, false);
        this.keeper = keeper;
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        LivingEntity owner = keeper.getOwner();
        if (owner == null || !owner.isAlive()) return false;

        // Search at the same selector cadence. Only ray-test threats closer than the best visible one.
        var level = owner.level();
        Mob nearest = null;
        double best = Double.POSITIVE_INFINITY;
        try {
            level.getEntities(MOBS, owner.getBoundingBox().inflate(16, 8, 16), HAS_TARGET, candidates);
            for (int i = 0; i < candidates.size(); i++) {
                Mob candidate = candidates.get(i);
                if (candidate == keeper || candidate == owner) continue;
                double distance = candidate.distanceToSqr(owner);
                if (distance >= best || !protectedTarget(candidate.getTarget(), owner)) continue;
                if (candidate instanceof IMagicSummon summon && summon.getSummoner() == owner) continue;
                if (!Utils.hasLineOfSight(level, keeper.getEyePosition(), candidate.getEyePosition(), false)) continue;
                best = distance;
                nearest = candidate;
            }
        } finally {
            candidates.clear();
        }
        targetMob = nearest;
        return nearest != null;
    }

    private static boolean protectedTarget(LivingEntity target, LivingEntity owner) {
        return target == owner || target instanceof IMagicSummon summon && summon.getSummoner() == owner;
    }

    @Override
    public void start() {
        keeper.setTarget(targetMob);
        super.start();
    }
}
