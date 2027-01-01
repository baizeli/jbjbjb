package miku.united_as_one.genesis.mixin.ironsspellbooks.rune.ice;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.redspace.ironsspellbooks.entity.spells.icicle.IcicleProjectile;
import miku.united_as_one.genesis.content.item.curios.rune.RuneType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = IcicleProjectile.class, remap = false)
public abstract class IcicleProjectileMixin {
    @ModifyReturnValue(method = "getSpeed", at = @At("RETURN"))
    private float genesis$speed(float speed) {
        var owner = ((IcicleProjectile) (Object) this).getOwner();
        return RuneType.ICE.equippedBy(owner) ? speed * 4.0F : speed;
    }
}
