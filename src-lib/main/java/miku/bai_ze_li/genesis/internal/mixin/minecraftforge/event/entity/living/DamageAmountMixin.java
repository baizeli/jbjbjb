package miku.bai_ze_li.genesis.internal.mixin.minecraftforge.event.entity.living;

import miku.bai_ze_li.genesis.internal.access.GenesisLivingEventAccess;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = {LivingHurtEvent.class, LivingDamageEvent.class}, remap = false)
public abstract class DamageAmountMixin implements GenesisLivingEventAccess {
    @Unique
    private boolean genesis$minimumDamageLocked;

    @Override
    public boolean genesis$isMinimumDamageLocked() {
        return genesis$minimumDamageLocked;
    }

    @Override
    public void genesis$setMinimumDamageLocked(boolean value) {
        genesis$minimumDamageLocked = value;
    }

    @ModifyVariable(method = "setAmount(F)V", at = @At("HEAD"), argsOnly = true)
    private float genesis$enforceMinimum(float amount) {
        if (!genesis$minimumDamageLocked) return amount;
        float current = (Object) this instanceof LivingHurtEvent hurt ? hurt.getAmount()
                : ((LivingDamageEvent) (Object) this).getAmount();
        return amount > current ? amount : current;
    }
}
