package miku.united_as_one.genesis.mixin.ironsspellbooks.rune.nature;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.redspace.ironsspellbooks.spells.nature.PoisonArrowSpell;
import miku.united_as_one.genesis.content.item.curios.rune.RuneType;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = PoisonArrowSpell.class, remap = false)
public abstract class PoisonArrowSpellMixin {
    @ModifyReturnValue(method = "getAOEDamage", at = @At("RETURN"))
    private float genesis$modifyAOEDamage(float value, int spellLevel, LivingEntity caster) {
        return RuneType.NATURE.equippedBy(caster) ? value * 2.0F : value;
    }
}
