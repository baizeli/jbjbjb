package miku.united_as_one.genesis.mixin.ironsspellbooks.rune.nature;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.redspace.ironsspellbooks.spells.nature.AcidOrbSpell;
import miku.united_as_one.genesis.content.item.curios.rune.RuneType;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = AcidOrbSpell.class, remap = false)
public abstract class AcidOrbSpellMixin {
    @ModifyReturnValue(method = "getRadius", at = @At("RETURN"))
    private float genesis$modifyRadius(float value, int spellLevel, LivingEntity caster) {
        return RuneType.NATURE.equippedBy(caster) ? value * 1.5F : value;
    }
}
