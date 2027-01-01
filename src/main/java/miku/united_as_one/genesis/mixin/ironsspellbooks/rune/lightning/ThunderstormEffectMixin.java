package miku.united_as_one.genesis.mixin.ironsspellbooks.rune.lightning;

import io.redspace.ironsspellbooks.effect.ThunderstormEffect;
import io.redspace.ironsspellbooks.entity.spells.LightningStrike;
import miku.united_as_one.genesis.content.item.curios.rune.RuneType;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = ThunderstormEffect.class, remap = false)
public abstract class ThunderstormEffectMixin {
    @ModifyArg(method = "lambda$applyEffectTick$1", index = 0, at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private static Entity genesis$enhanceLightningStrike(Entity spawned) {
        if (spawned instanceof LightningStrike strike && RuneType.LIGHTNING.equippedBy(strike.getOwner())) {
            strike.tickCount = 14;
        }
        return spawned;
    }
}
