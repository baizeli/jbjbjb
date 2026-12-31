package miku.united_as_one.genesis.mixin.minecraft.world.effect;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.spell.chaos.reverse_plague.ReversePlagueBindings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MobEffect.class)
public class MobEffectMixin {
    @Shadow @Final private MobEffectCategory category;

    // 处理瞬间型药水
    @Inject(method = "applyInstantenousEffect", at = @At("HEAD"), cancellable = true)
    private void applyInstantenousEffect(Entity source, Entity indirectSource, LivingEntity livingEntity, int amplifier, double health, CallbackInfo ci) {
        ServerLevel serverLevel = (ServerLevel) livingEntity.level();

        MobEffect mobEffect = ((MobEffect) (Object) this);
        if (//livingEntity instanceof BloodBoss && TODO: 移植完血老板记得把这个加上
                !mobEffect.isBeneficial() &&
                        !mobEffect.getDescriptionId().contains(Genesis.MOD_ID) &&
                        !mobEffect.getDescriptionId().contains("irons_spellbooks")) {
            ci.cancel();
        }

        var bindings = ReversePlagueBindings.get(serverLevel);
        if (bindings.isEmpty()) return;

        LivingEntity target = bindings.activeTarget(serverLevel, livingEntity);
        if (target != null) {
            if (this.category == MobEffectCategory.HARMFUL) {
                mobEffect.applyInstantenousEffect(source, indirectSource, target, amplifier, health);
            }
            ci.cancel();
        } else if (this.category == MobEffectCategory.BENEFICIAL
                && bindings.blocksBenefit(serverLevel, livingEntity)) {
            ci.cancel();
        }
    }
}
