package miku.united_as_one.genesis.mixin.minecraft.client.gui.font;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.VertexConsumer;
import miku.united_as_one.genesis.client.fonts.WaveGlyphRenderer;
import miku.united_as_one.genesis.client.fonts.WaveGradient;
import miku.united_as_one.genesis.mixin.minecraft.network.chat.TextColorAccessor;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.network.chat.Style;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.client.gui.Font$StringRenderOutput")
public abstract class WaveGlyphMixin {
    @Shadow @Final public float dimFactor;
    @Unique private long genesis$waveTime;

    // Keep vanilla shaping, glyph lookup, decorations, advance and shadow positioning.
    @WrapWithCondition(method = "accept", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Font;renderChar(Lnet/minecraft/client/gui/font/glyphs/BakedGlyph;"
                    + "ZZFFFLorg/joml/Matrix4f;Lcom/mojang/blaze3d/vertex/VertexConsumer;FFFFI)V"))
    private boolean genesis$wave(Font font, BakedGlyph glyph, boolean bold, boolean italic,
                                 float boldOffset, float x, float y, Matrix4f pose, VertexConsumer out,
                                 float red, float green, float blue, float alpha, int light,
                                 @Local(argsOnly = true, ordinal = 0) int index, @Local(argsOnly = true) Style style) {
        var color = style.getColor();
        if (color == null || color.getValue() != 0xFFFFFF) return true;
        String name = ((TextColorAccessor) (Object) color).genesis$name();
        WaveGradient wave;
        if ("blood_wave".equalsIgnoreCase(name)) wave = WaveGradient.BLOOD;
        else if ("celestial_wave".equalsIgnoreCase(name)) wave = WaveGradient.CELESTIAL;
        else return true;

        if (genesis$waveTime == 0) genesis$waveTime = Util.getMillis();
        WaveGlyphRenderer.draw(wave, genesis$waveTime, index, glyph, italic, x, y, pose, out, dimFactor, alpha, light);
        if (bold) WaveGlyphRenderer.draw(wave, genesis$waveTime, index, glyph, italic, x + boldOffset, y,
                pose, out, dimFactor, alpha, light);
        return false;
    }
}
