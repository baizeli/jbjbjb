package miku.united_as_one.genesis.mixin.ironsspellbooks.rune.fire;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.redspace.ironsspellbooks.entity.spells.magma_ball.FireField;
import io.redspace.ironsspellbooks.spells.fire.ScorchSpell;
import miku.united_as_one.genesis.content.item.curios.rune.RuneType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = ScorchSpell.class, remap = false)
public abstract class ScorchSpellMixin {
    @ModifyReturnValue(method = "getDamage", at = @At("RETURN"))
    private float genesis$modifyDamage(float value, int spellLevel, LivingEntity caster) {
        return RuneType.FIRE.equippedBy(caster) ? value * 1.5F : value;
    }

    @ModifyReturnValue(method = "getRadius", at = @At("RETURN"))
    private float genesis$modifyRadius(float value, LivingEntity caster) {
        return RuneType.FIRE.equippedBy(caster) ? value + 2.0F : value;
    }

    @ModifyArg(method = "onCast", index = 0, at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private Entity genesis$enhanceFireField(Entity spawned) {
        if (spawned instanceof FireField field && RuneType.FIRE.equippedBy(field.getOwner())) {
            field.setDuration(field.getDuration() * 2);
        }
        return spawned;
    }
}
