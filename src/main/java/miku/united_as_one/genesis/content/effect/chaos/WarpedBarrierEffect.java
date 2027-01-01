package miku.united_as_one.genesis.content.effect.chaos;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.effect.EffectRegistry;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import org.jetbrains.annotations.NotNull;

public final class WarpedBarrierEffect extends MobEffect {
    private static final String AMOUNT = Genesis.MOD_ID + ":shield_amount";
    private static final String PREVIOUS = Genesis.MOD_ID + ":shield_previous";

    public WarpedBarrierEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFF0000);
    }

    public static void convertHealth(LivingEntity entity, int duration, double multiplier) {
        var effect = EffectRegistry.WARPED_BARRIER.get();
        if (entity.level().isClientSide || duration <= 0 || !entity.isAlive()
                || (entity.hasEffect(effect) && !entity.removeEffect(effect))) {
            return;
        }
        float health = entity.getHealth();
        float cost = health * 0.9F;
        if (!entity.addEffect(new MobEffectInstance(effect, duration, 0, false, false, false))) {
            return;
        }
        float shield = (float) (cost * multiplier);
        float previous = entity.getAbsorptionAmount();
        var data = entity.getPersistentData();
        data.putFloat(AMOUNT, shield);
        data.putFloat(PREVIOUS, previous);
        entity.setHealth(health - cost);
        entity.setAbsorptionAmount(previous + shield);
    }

    @Override
    public void removeAttributeModifiers(@NotNull LivingEntity entity, @NotNull AttributeMap attributes, int amplifier) {
        if (!entity.level().isClientSide && !entity.hasEffect(this)) {
            var data = entity.getPersistentData();
            // Old saves have only AMOUNT. Never restore consumed hearts or charge a pre-existing shield.
            float current = entity.getAbsorptionAmount();
            float remaining = Math.max(0, current - data.getFloat(PREVIOUS));
            entity.setAbsorptionAmount(current - Math.min(remaining, data.getFloat(AMOUNT)));
            data.remove(AMOUNT);
            data.remove(PREVIOUS);
        }
        super.removeAttributeModifiers(entity, attributes, amplifier);
    }
}
