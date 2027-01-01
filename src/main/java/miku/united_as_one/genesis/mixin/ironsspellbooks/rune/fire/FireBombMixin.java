package miku.united_as_one.genesis.mixin.ironsspellbooks.rune.fire;

import io.redspace.ironsspellbooks.entity.spells.magma_ball.FireBomb;
import io.redspace.ironsspellbooks.entity.spells.magma_ball.FireField;
import miku.united_as_one.genesis.content.item.curios.rune.RuneType;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = FireBomb.class, remap = false)
public abstract class FireBombMixin {
    @ModifyArg(method = "createFireField", index = 0, at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private Entity genesis$enhanceFireField(Entity spawned) {
        if (spawned instanceof FireField field && RuneType.FIRE.equippedBy(field.getOwner())) {
            field.setDuration(field.getDuration() * 2);
        }
        return spawned;
    }
}
