package miku.united_as_one.genesis.content.item.curios;

import miku.united_as_one.genesis.compat.curios.GenesisCurios;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.SlotContext;

import java.util.List;

public class EternalRing extends GenesisCurioItem {
    public EternalRing(Properties properties) {
        super(properties);
    }

    public static boolean equippedBy(@Nullable LivingEntity entity) {
        return GenesisCurios.has(entity, stack -> stack.getItem() instanceof EternalRing);
    }

    @Override
    public void onEquip(SlotContext slot, ItemStack previous, ItemStack stack) {
        LivingEntity wearer = slot.entity();
        clearElementalState(wearer);
        if (wearer.level().isClientSide || wearer.getActiveEffects().isEmpty()) return;
        // Removing an effect can fire other mods' callbacks which mutate the effect map.
        for (var instance : List.copyOf(wearer.getActiveEffects())) {
            if (blocks(instance.getEffect())) wearer.removeEffect(instance.getEffect());
        }
    }

    @Override
    public void curioTick(SlotContext slot, ItemStack stack) {
        clearElementalState(slot.entity());
    }

    static boolean blocks(MobEffect effect) {
        return effect != MobEffects.BAD_OMEN && effect.getCategory() == MobEffectCategory.HARMFUL;
    }

    static boolean blocks(DamageSource source) {
        return source.is(DamageTypeTags.IS_LIGHTNING) || source.is(DamageTypeTags.IS_FREEZING)
                || source.is(DamageTypeTags.IS_FIRE);
    }

    static void clearElementalState(LivingEntity wearer) {
        if (wearer.getTicksFrozen() > 0) wearer.setTicksFrozen(0);
        if (wearer.isOnFire()) wearer.clearFire();
    }
}
