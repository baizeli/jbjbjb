package miku.united_as_one.genesis.mixin.minecraft.world.entity;

import miku.united_as_one.genesis.content.spell.chaos.reverse_plague.ReversePlagueBindings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
    private void addEffect(MobEffectInstance effectInstance, Entity entity, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity living = (LivingEntity) (Object) this;

        if (!(living.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        var bindings = ReversePlagueBindings.get(serverLevel);
        if (bindings.isEmpty()) return;

        LivingEntity target = bindings.activeTarget(serverLevel, living);
        if (target != null) {
            if (effectInstance.effect.getCategory() == MobEffectCategory.HARMFUL) {
                target.addEffect(effectInstance);
            }
            cir.cancel();
        } else if (effectInstance.effect.getCategory() == MobEffectCategory.BENEFICIAL
                && bindings.blocksBenefit(serverLevel, living)) {
            cir.cancel();
        }
    }
}
