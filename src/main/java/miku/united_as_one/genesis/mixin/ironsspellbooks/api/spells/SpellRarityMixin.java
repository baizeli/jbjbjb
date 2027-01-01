package miku.united_as_one.genesis.mixin.ironsspellbooks.api.spells;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import miku.united_as_one.genesis.content.spell.rarity.InnateRarity;
import net.minecraft.ChatFormatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Arrays;

@Mixin(value = SpellRarity.class, remap = false)
public class SpellRarityMixin {
    private SpellRarityMixin(String name, int ordinal, int value) {
        throw new AssertionError();
    }

    // Use the enum's real constructor. Both values() and the codec must see INNATE on first access.
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE",
            target = "Lio/redspace/ironsspellbooks/api/spells/SpellRarity;$values()[Lio/redspace/ironsspellbooks/api/spells/SpellRarity;"))
    private static SpellRarity[] genesis$appendInnate(SpellRarity[] original) {
        for (SpellRarity rarity : original) {
            if ("INNATE".equals(rarity.name())) return original;
        }
        int index = original.length;
        var extended = Arrays.copyOf(original, index + 1);
        extended[index] = (SpellRarity) (Object) new SpellRarityMixin("INNATE", index, 5);
        return extended;
    }

    @Inject(method = "getChatFormatting", at = @At("HEAD"), cancellable = true)
    private void genesis$getInnateFormatting(CallbackInfoReturnable<ChatFormatting> cir) {
        if (InnateRarity.is((SpellRarity) (Object) this)) cir.setReturnValue(ChatFormatting.YELLOW);
    }
}
