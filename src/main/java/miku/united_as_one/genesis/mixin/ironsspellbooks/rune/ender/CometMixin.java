package miku.united_as_one.genesis.mixin.ironsspellbooks.rune.ender;

import io.redspace.ironsspellbooks.entity.spells.comet.Comet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = Comet.class, remap = false)
public abstract class CometMixin {
    @ModifyArg(method = "impactParticles", index = 1, at = @At(value = "INVOKE",
            target = "Lio/redspace/ironsspellbooks/particle/BlastwaveParticleOptions;<init>(Lorg/joml/Vector3f;F)V"))
    private float genesis$impactScale(float scale) {
        // Use the saved radius even when equipment changes after launch.
        return scale * ((Comet) (Object) this).getExplosionRadius() / 2.0F;
    }
}
