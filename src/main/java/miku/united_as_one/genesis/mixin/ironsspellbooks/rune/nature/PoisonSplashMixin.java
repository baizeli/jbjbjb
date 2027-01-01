package miku.united_as_one.genesis.mixin.ironsspellbooks.rune.nature;

import io.redspace.ironsspellbooks.entity.spells.poison_cloud.PoisonCloud;
import io.redspace.ironsspellbooks.entity.spells.poison_cloud.PoisonSplash;
import miku.united_as_one.genesis.content.item.curios.rune.RuneType;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = PoisonSplash.class, remap = false)
public abstract class PoisonSplashMixin {
    @ModifyArg(method = "createPoisonCloud", index = 0, at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private Entity genesis$enhancePoisonCloud(Entity spawned) {
        if (spawned instanceof PoisonCloud cloud && RuneType.NATURE.equippedBy(cloud.getOwner())) {
            cloud.setRadius(cloud.getRadius() * 2.0F);
            cloud.setDamage(cloud.getDamage() * 2.0F);
        }
        return spawned;
    }
}
