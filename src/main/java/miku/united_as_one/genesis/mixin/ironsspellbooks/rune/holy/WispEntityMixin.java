package miku.united_as_one.genesis.mixin.ironsspellbooks.rune.holy;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.redspace.ironsspellbooks.entity.spells.wisp.WispEntity;
import io.redspace.ironsspellbooks.registries.MobEffectRegistry;
import miku.united_as_one.genesis.content.item.curios.rune.RuneType;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = WispEntity.class, remap = false)
public abstract class WispEntityMixin {
    @Shadow @Nullable private Entity cachedOwner;

    @WrapOperation(method = "tick", remap = true, at = @At(value = "INVOKE", remap = false,
            target = "Lio/redspace/ironsspellbooks/damage/DamageSources;applyDamage(Lnet/minecraft/world/entity/Entity;FLnet/minecraft/world/damagesource/DamageSource;)Z"))
    private boolean genesis$markTarget(Entity target, float damage, DamageSource source, Operation<Boolean> original) {
        boolean hit = original.call(target, damage, source);
        if (target instanceof LivingEntity living && cachedOwner != null && RuneType.HOLY.equippedBy(cachedOwner)) {
            int duration = Mth.ceil(living.distanceTo(cachedOwner) * 20.0F);
            living.addEffect(new MobEffectInstance(MobEffectRegistry.GUIDING_BOLT.get(), duration));
        }
        return hit;
    }
}
