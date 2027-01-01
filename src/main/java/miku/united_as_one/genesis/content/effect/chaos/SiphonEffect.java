package miku.united_as_one.genesis.content.effect.chaos;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

public final class SiphonEffect extends MobEffect {
    public static final int HEALTH_COST_PERCENT = 2;

    public SiphonEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFF0000);
    }

    @Override
    public void applyEffectTick(@NotNull LivingEntity entity, int amplifier) {
        if (!entity.level().isClientSide && entity.level().getGameTime() % 20 == 0) {
            entity.hurt(entity.damageSources().genericKill(), entity.getMaxHealth() * (HEALTH_COST_PERCENT / 100.0F));
        }
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }
}
