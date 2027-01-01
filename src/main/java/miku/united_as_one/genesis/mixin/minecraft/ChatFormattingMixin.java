package miku.united_as_one.genesis.mixin.minecraft;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.ChatFormatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Arrays;

@Mixin(ChatFormatting.class)
class ChatFormattingMixin {
    private ChatFormattingMixin(String name, int ordinal, String label, char code, int colorIndex, Integer colorValue) {
        throw new AssertionError();
    }

    // Expand the initial array before vanilla publishes it and builds the name lookup.
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/ChatFormatting;$values()[Lnet/minecraft/ChatFormatting;"))
    private static ChatFormatting[] genesis$waveFormats(ChatFormatting[] original) {
        int base = original.length;
        var formats = Arrays.copyOf(original, base + 2);
        formats[base] = (ChatFormatting) (Object) new ChatFormattingMixin(
                "BLOOD_WAVE", base, "BLOOD_WAVE", 'v', 12, 0xFFFFFF);
        formats[base + 1] = (ChatFormatting) (Object) new ChatFormattingMixin(
                "CELESTIAL_WAVE", base + 1, "CELESTIAL_WAVE", 'w', 13, 0xFFFFFF);
        return formats;
    }
}
