package miku.united_as_one.genesis.mixin.ironsspellbooks.rune.fire;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.spells.fire.FlamingStrikeSpell;
import miku.united_as_one.genesis.compat.ironsspellbooks.rune.FireRuneStrike;
import miku.united_as_one.genesis.content.item.curios.rune.RuneType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = FlamingStrikeSpell.class, remap = false)
public abstract class FlamingStrikeSpellMixin extends AbstractSpell {
    @Shadow
    private float getDamage(int spellLevel, LivingEntity caster) {
        throw new AssertionError();
    }

    @Inject(method = "getEffectiveCastTime", at = @At("HEAD"), cancellable = true)
    private void genesis$instant(int spellLevel, @Nullable LivingEntity caster, CallbackInfoReturnable<Integer> cir) {
        if (RuneType.FIRE.equippedBy(caster)) cir.setReturnValue(0);
    }

    @Inject(method = "onCast", at = @At("HEAD"), cancellable = true)
    private void genesis$dash(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData magic,
                              CallbackInfo ci) {
        if (!RuneType.FIRE.equippedBy(caster)) return;
        var eye = caster.getEyePosition();
        var forward = caster.getForward();
        var end = FireRuneStrike.endpoint(level, eye, forward);
        var target = FireRuneStrike.closest(level, caster, end.subtract(eye), forward);
        if (target != null) {
            end = FireRuneStrike.hit(level, caster, target, forward, end, getDamage(spellLevel, caster),
                    getDamageSource(caster));
        }
        FireRuneStrike.dash(level, caster, eye, end, forward);
        super.onCast(level, spellLevel, caster, source, magic);
        ci.cancel();
    }
}
