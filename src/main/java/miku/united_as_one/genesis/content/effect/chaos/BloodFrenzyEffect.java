package miku.united_as_one.genesis.content.effect.chaos;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class BloodFrenzyEffect extends MobEffect {
    public static final float DAMAGE_MULTIPLIER = 2.0F;

    public BloodFrenzyEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFF0000);
    }

    @Override
    public void applyEffectTick(@NotNull LivingEntity entity, int amplifier) {
        if (!entity.level().isClientSide && entity.level().getGameTime() % 20 == 0) {
            entity.heal(amplifier + 1.0F);
        }
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }

    /** One reach query, shared by the movement impulse and the local attack. */
    public static List<LivingEntity> pullTowardsTargets(Player player) {
        var targets = player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(player.getEntityReach()),
                target -> target != player && target.isAlive() && player.canReach(target, 0));
        LivingEntity nearest = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity target : targets) {
            double distance = player.distanceToSqr(target);
            if (distance < best) {
                nearest = target;
                best = distance;
            }
        }
        if (nearest != null) {
            double dx = nearest.getX() - player.getX();
            double dz = nearest.getZ() - player.getZ();
            double horizontal = Math.sqrt(dx * dx + dz * dz);
            if (horizontal > 0) {
                player.push(dx / horizontal * 0.1D, 0, dz / horizontal * 0.1D);
            }
        }
        return targets;
    }
}
