package miku.united_as_one.genesis.mixin.ironsspellbooks.rune.fire;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.redspace.ironsspellbooks.spells.fire.MagmaBombSpell;
import miku.united_as_one.genesis.content.item.curios.rune.RuneType;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = MagmaBombSpell.class, remap = false)
public abstract class MagmaBombSpellMixin {
    @ModifyReturnValue(method = "getAoeDamage", at = @At("RETURN"))
    private float genesis$modifyAoeDamage(float value, int spellLevel, LivingEntity caster) {
        return RuneType.FIRE.equippedBy(caster) ? value * 1.5F : value;
    }

    @ModifyReturnValue(method = "getRadius", at = @At("RETURN"))
    private float genesis$modifyRadius(float value, int spellLevel, LivingEntity caster) {
        return RuneType.FIRE.equippedBy(caster) ? value + 2.0F : value;
    }
}
