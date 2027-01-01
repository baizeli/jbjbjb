package miku.united_as_one.genesis.mixin.minecraft;

import miku.united_as_one.genesis.content.spell.chaos.reverse_plague.ReversePlagueBindings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MobEffect.class)
abstract class MobEffectMixin {
    @Inject(method = "applyInstantenousEffect", at = @At("HEAD"), cancellable = true)
    private void genesis$redirectInstant(Entity source, Entity indirect, LivingEntity living,
                                         int amplifier, double strength, CallbackInfo ci) {
        if (!(living.level() instanceof ServerLevel level)) return;
        MobEffect effect = (MobEffect) (Object) this;
        LivingEntity recipient = ReversePlagueBindings.get(level).recipient(level, living, effect.getCategory());
        if (recipient == living) return;
        if (recipient != null) effect.applyInstantenousEffect(source, indirect, recipient, amplifier, strength);
        ci.cancel();
    }
}
