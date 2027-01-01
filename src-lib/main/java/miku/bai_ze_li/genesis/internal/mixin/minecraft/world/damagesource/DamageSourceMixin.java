package miku.bai_ze_li.genesis.internal.mixin.minecraft.world.damagesource;

import miku.bai_ze_li.genesis.api.damage.GenesisDamageTypeTags;
import miku.bai_ze_li.genesis.internal.access.GenesisDamageSourceAccess;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DamageSource.class)
public class DamageSourceMixin implements GenesisDamageSourceAccess {
    @Unique
    private boolean genesis$bypassArmor;
    @Unique
    private boolean genesis$bypassAll;

    @Override
    public void genesis$setBypassArmor(boolean value) {
        this.genesis$bypassArmor = value;
    }

    @Override
    public boolean genesis$hasBypassArmor() {
        return this.genesis$bypassArmor;
    }

    @Override
    public void genesis$setBypassAll(boolean value) {
        genesis$bypassAll = value;
    }

    @Override
    public boolean genesis$hasBypassAll() {
        return genesis$bypassAll;
    }

    @Inject(method = "is(Lnet/minecraft/tags/TagKey;)Z", at = @At("HEAD"), cancellable = true)
    private void genesis$checkBypass(TagKey<DamageType> tag, CallbackInfoReturnable<Boolean> result) {
        if (tag == GenesisDamageTypeTags.BYPASSES_ALL) {
            if (genesis$bypassAll) result.setReturnValue(true);
            return;
        }
        if (tag == GenesisDamageTypeTags.BYPASSES_ARMOR) {
            if (genesis$bypassArmor) result.setReturnValue(true);
            return;
        }
        if (!genesis$isBypassAllTag(tag)) return;
        if (genesis$bypassAll || tag == DamageTypeTags.BYPASSES_ARMOR && genesis$bypassArmor) {
            result.setReturnValue(true);
            return;
        }
        var type = ((DamageSource) (Object) this).typeHolder();
        if (type.is(GenesisDamageTypeTags.BYPASSES_ALL)
                || tag == DamageTypeTags.BYPASSES_ARMOR && type.is(GenesisDamageTypeTags.BYPASSES_ARMOR)) {
            result.setReturnValue(true);
        }
    }

    @Unique
    private static boolean genesis$isBypassAllTag(TagKey<DamageType> tagKey) {
        return tagKey == DamageTypeTags.BYPASSES_ARMOR
                || tagKey == DamageTypeTags.BYPASSES_SHIELD
                || tagKey == DamageTypeTags.BYPASSES_INVULNERABILITY
                || tagKey == DamageTypeTags.BYPASSES_COOLDOWN
                || tagKey == DamageTypeTags.BYPASSES_RESISTANCE
                || tagKey == DamageTypeTags.BYPASSES_EFFECTS;
    }
}
