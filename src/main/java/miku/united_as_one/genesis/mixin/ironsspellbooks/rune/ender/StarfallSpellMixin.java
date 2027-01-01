package miku.united_as_one.genesis.mixin.ironsspellbooks.rune.ender;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.redspace.ironsspellbooks.entity.spells.comet.Comet;
import io.redspace.ironsspellbooks.spells.ender.StarfallSpell;
import miku.united_as_one.genesis.content.item.curios.rune.RuneType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = StarfallSpell.class, remap = false)
public abstract class StarfallSpellMixin {
    @ModifyReturnValue(method = "getDamage", at = @At("RETURN"))
    private float genesis$modifyDamage(float value, int spellLevel, LivingEntity caster) {
        return RuneType.ENDER.equippedBy(caster) ? value * 2.0F : value;
    }

    @ModifyArg(method = "shootComet", index = 0, at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private Entity genesis$enhanceComet(Entity spawned) {
        if (spawned instanceof Comet comet && RuneType.ENDER.equippedBy(comet.getOwner())) {
            comet.setExplosionRadius(comet.getExplosionRadius() * 4.0F);
        }
        return spawned;
    }
}
