package miku.united_as_one.genesis.api.spell;

import miku.united_as_one.genesis.content.effect.EffectTags;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;

public final class SpellEffectUtil {
    private SpellEffectUtil() {
    }

    public static boolean isAffectedByChaosEffect(LivingEntity entity) {
        for (var instance : entity.getActiveEffects()) {
            if (BuiltInRegistries.MOB_EFFECT.wrapAsHolder(instance.getEffect()).is(EffectTags.CHAOS_EFFECT)) {
                return true;
            }
        }
        return false;
    }
}
