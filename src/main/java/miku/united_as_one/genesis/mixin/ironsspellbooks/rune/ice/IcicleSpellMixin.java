package miku.united_as_one.genesis.mixin.ironsspellbooks.rune.ice;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.redspace.ironsspellbooks.spells.ice.IcicleSpell;
import miku.united_as_one.genesis.content.item.curios.rune.RuneType;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = IcicleSpell.class, remap = false)
public abstract class IcicleSpellMixin {
    @ModifyReturnValue(method = "getDamage", at = @At("RETURN"))
    private float genesis$modifyDamage(float value, int spellLevel, LivingEntity caster) {
        return RuneType.ICE.equippedBy(caster) ? value + caster.getArmorValue() * 0.25F : value;
    }
}
