package miku.united_as_one.genesis.mixin.ironsspellbooks.rune.holy;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.redspace.ironsspellbooks.entity.spells.HealingAoe;
import io.redspace.ironsspellbooks.spells.holy.HealingCircleSpell;
import miku.united_as_one.genesis.content.item.curios.rune.RuneType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = HealingCircleSpell.class, remap = false)
public abstract class HealingCircleSpellMixin {
    @ModifyReturnValue(method = "getRadius", at = @At("RETURN"))
    private float genesis$modifyRadius(float value, int spellLevel, LivingEntity caster) {
        return RuneType.HOLY.equippedBy(caster) ? value * 3.0F : value;
    }

    @ModifyArg(method = "onCast", index = 0, at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private Entity genesis$enhanceHealingAoe(Entity spawned) {
        if (spawned instanceof HealingAoe circle && RuneType.HOLY.equippedBy(circle.getOwner())) {
            circle.setReapplicationDelay((circle.getReapplicationDelay() + 1) / 2);
        }
        return spawned;
    }
}
