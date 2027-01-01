package miku.united_as_one.genesis.mixin.ironsspellbooks.rune.ice;

import io.redspace.ironsspellbooks.entity.spells.ice_block.IceBlockProjectile;
import io.redspace.ironsspellbooks.spells.ice.IceBlockSpell;
import miku.united_as_one.genesis.content.item.curios.rune.RuneType;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = IceBlockSpell.class, remap = false)
public abstract class IceBlockSpellMixin {
    @ModifyArg(method = "onCast", index = 0, at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private Entity genesis$enhanceIceBlockProjectile(Entity spawned) {
        if (spawned instanceof IceBlockProjectile block && RuneType.ICE.equippedBy(block.getOwner())) {
            block.setAirTime(0);
        }
        return spawned;
    }
}
