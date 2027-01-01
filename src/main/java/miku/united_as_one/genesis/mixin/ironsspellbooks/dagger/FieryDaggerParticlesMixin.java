package miku.united_as_one.genesis.mixin.ironsspellbooks.dagger;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import io.redspace.ironsspellbooks.entity.spells.fiery_dagger.FieryDaggerEntity;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import miku.united_as_one.genesis.content.entity.dagger.BloodDaggerEntity;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FieryDaggerEntity.class)
public abstract class FieryDaggerParticlesMixin {
    // Blood daggers already emit their own center particle during both delayed and flying phases.
    @WrapWithCondition(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
    private boolean genesis$skipDaggerEmbers(Level level, ParticleOptions particle, double x, double y, double z,
                                             double vx, double vy, double vz) {
        return particle != ParticleHelper.EMBERS || !((Object) this instanceof BloodDaggerEntity);
    }
}
