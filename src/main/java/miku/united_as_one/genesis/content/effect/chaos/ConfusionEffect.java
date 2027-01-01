package miku.united_as_one.genesis.content.effect.chaos;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

public final class ConfusionEffect extends MobEffect {
    public ConfusionEffect() {
        super(MobEffectCategory.HARMFUL, 0xFF0000);
    }

    @Override
    public void applyEffectTick(@NotNull LivingEntity entity, int amplifier) {
        if (entity.level() instanceof ServerLevel serverLevel) {
            RandomSource random = serverLevel.random;
            entity.setDeltaMovement(
                (random.nextDouble() - 0.5) * 0.5,
                entity.getDeltaMovement().y,
                (random.nextDouble() - 0.5) * 0.5
            );
            if (random.nextInt(3) == 0) {
                serverLevel.sendParticles(
                        ParticleTypes.SCULK_SOUL,
                        entity.getRandomX(0.6D),
                        entity.getRandomY(),
                        entity.getRandomZ(0.6D),
                        1,
                        0.08D,
                        0.12D,
                        0.08D,
                        0.01D
                );
            }
        }

    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }
}
