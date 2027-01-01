package miku.united_as_one.genesis.mixin.ironsspellbooks.rune.ice;

import io.redspace.ironsspellbooks.entity.spells.ice_block.IceBlockProjectile;
import miku.united_as_one.genesis.content.item.curios.rune.RuneType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = IceBlockProjectile.class, remap = false)
public abstract class IceBlockProjectileMixin {
    @Shadow
    private void handleFalling() {
        throw new AssertionError();
    }

    @Inject(method = "tick", remap = true, at = @At(value = "INVOKE", remap = false,
            target = "Lio/redspace/ironsspellbooks/entity/spells/ice_block/IceBlockProjectile;handleFalling()V"))
    private void genesis$secondFallCheck(CallbackInfo ci) {
        // The rune grants a second fall and impact check, including on the landing tick.
        if (RuneType.ICE.equippedBy(((IceBlockProjectile) (Object) this).getOwner())) handleFalling();
    }

    @Inject(method = "lambda$doImpactDamage$0", at = @At(value = "INVOKE",
            target = "Lio/redspace/ironsspellbooks/damage/DamageSources;applyDamage(Lnet/minecraft/world/entity/Entity;FLnet/minecraft/world/damagesource/DamageSource;)Z"))
    private void genesis$slow(float radius, Entity target, CallbackInfo ci) {
        if (target instanceof LivingEntity living && RuneType.ICE.equippedBy(((IceBlockProjectile) (Object) this).getOwner())) {
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 160, 4));
        }
    }
}
