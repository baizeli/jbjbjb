package miku.united_as_one.genesis.mixin.minecraft;

import miku.united_as_one.genesis.content.spell.chaos.reverse_plague.ReversePlagueBindings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At("HEAD"), cancellable = true)
    private void genesis$redirectEffect(MobEffectInstance instance, Entity source, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity living = (LivingEntity) (Object) this;
        if (!(living.level() instanceof ServerLevel level)) return;
        var bindings = ReversePlagueBindings.get(level);
        if (bindings.isEmpty()) return;
        LivingEntity recipient = bindings.recipient(level, living, instance.getEffect().getCategory());
        if (recipient == living) return;
        if (recipient != null) recipient.addEffect(instance);
        // The original entity did not receive the effect, even when the transfer succeeded.
        cir.setReturnValue(false);
    }
}
