package miku.united_as_one.genesis.client.fonts;

import com.mojang.blaze3d.vertex.VertexConsumer;
import miku.united_as_one.genesis.mixin.minecraft.client.gui.font.BakedGlyphAccessor;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import org.joml.Matrix4f;

public final class WaveGlyphRenderer {
    private WaveGlyphRenderer() {}

    public static void draw(WaveGradient wave, long millis, int index, BakedGlyph glyph, boolean italic,
                            float x, float y, Matrix4f pose, VertexConsumer out, float dim, float alpha, int light) {
        if (wave == WaveGradient.BLOOD) {
            y += (float) Math.sin(millis * .045 + index * 2.9F) * .35F;
            x += (float) Math.cos(millis * .045 + index * 3.7F) * .35F;
        } else {
            y += (float) Math.cos(millis / 200.0 + index);
        }
        BakedGlyphAccessor bounds = (BakedGlyphAccessor) glyph;
        float p = wave.phase(millis, index);
        float edge = wave.boundary(p);
        float end = p + wave.span();
        if (edge < end) {
            float fraction = (edge - p) / wave.span();
            strip(bounds, italic, x, y, pose, out, dim, alpha, light, 0, fraction,
                    wave.rgb(p), wave.rgb(edge));
            float reset = edge == 1 ? 1 : 0;
            strip(bounds, italic, x, y, pose, out, dim, alpha, light, fraction, 1,
                    wave.rgb(edge - reset), wave.rgb(end - reset));
        } else {
            strip(bounds, italic, x, y, pose, out, dim, alpha, light, 0, 1, wave.rgb(p), wave.rgb(end));
        }
    }

    private static void strip(BakedGlyphAccessor glyph, boolean italic, float x, float y, Matrix4f pose,
                              VertexConsumer out, float dim, float alpha, int light,
                              float from, float to, int left, int right) {
        float width = glyph.genesis$right() - glyph.genesis$left();
        float u = glyph.genesis$u1() - glyph.genesis$u0();
        float x0 = x + glyph.genesis$left() + width * from, x1 = x + glyph.genesis$left() + width * to;
        float u0 = glyph.genesis$u0() + from * u, u1 = glyph.genesis$u0() + to * u;
        float top = y + glyph.genesis$up() - 3, bottom = y + glyph.genesis$down() - 3;
        float tiltTop = italic ? 1 - .25F * glyph.genesis$up() : 0;
        float tiltBottom = italic ? 1 - .25F * glyph.genesis$down() : 0;
        vertex(pose, out, x0 + tiltTop, top, u0, glyph.genesis$v0(), left, dim, alpha, light);
        vertex(pose, out, x0 + tiltBottom, bottom, u0, glyph.genesis$v1(), left, dim, alpha, light);
        vertex(pose, out, x1 + tiltBottom, bottom, u1, glyph.genesis$v1(), right, dim, alpha, light);
        vertex(pose, out, x1 + tiltTop, top, u1, glyph.genesis$v0(), right, dim, alpha, light);
    }

    private static void vertex(Matrix4f pose, VertexConsumer out, float x, float y, float u, float v,
                               int rgb, float dim, float a, int light) {
        out.vertex(pose, x, y, 0).color((rgb >> 16 & 255) * dim / 255F, (rgb >> 8 & 255) * dim / 255F,
                (rgb & 255) * dim / 255F, a).uv(u, v).uv2(light).endVertex();
    }
}
