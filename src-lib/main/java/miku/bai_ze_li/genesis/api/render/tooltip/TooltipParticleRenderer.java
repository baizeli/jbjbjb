package miku.bai_ze_li.genesis.api.render.tooltip;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** All quads share the GUI plane and use additive blending. Depth only modulates brightness. */
final class TooltipParticleRenderer {
    private final Map<ResourceLocation, List<TooltipParticle>> batches = new Object2ObjectOpenHashMap<>();
    private final List<List<TooltipParticle>> pool = new ArrayList<>();
    private final Matrix4f transform = new Matrix4f();

    void render(GuiGraphics graphics, List<TooltipParticle> particles, float partialTick) {
        int count = 0;
        for (int i = 0; i < particles.size(); i++) {
            var particle = particles.get(i);
            var texture = particle.textureInfo.texture;
            var batch = batches.get(texture);
            if (batch == null) {
                if (count == pool.size()) pool.add(new ArrayList<>());
                batch = pool.get(count++);
                batches.put(texture, batch);
            }
            batch.add(particle);
        }

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        try {
            RenderSystem.setShaderColor(1, 1, 1, 1);
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            var buffer = Tesselator.getInstance().getBuilder();
            var pose = graphics.pose().last().pose();
            for (int i = 0; i < count; i++) {
                var batch = pool.get(i);
                RenderSystem.setShaderTexture(0, batch.get(0).textureInfo.texture);
                buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                for (int j = 0; j < batch.size(); j++) {
                    quad(buffer, pose, batch.get(j), partialTick);
                }
                BufferUploader.drawWithShader(buffer.end());
            }
        } finally {
            for (int i = 0; i < count; i++) pool.get(i).clear();
            batches.clear();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        }
    }

    private void quad(BufferBuilder buffer, Matrix4f pose, TooltipParticle particle, float partialTick) {
        var matrix = transform.set(pose).translate(particle.getRenderX(partialTick), particle.getRenderY(partialTick), 0);
        if (particle.rotationSpeed != 0) {
            float rotation = particle.rotation + particle.rotationSpeed * partialTick;
            matrix.rotateZ(rotation * Mth.DEG_TO_RAD);
        }
        int color = particle.getCurrentColor();
        float light = particle.config.enableDepthLayers && particle.depthLayer > 0
                ? Mth.clamp(1 - particle.depthLayer * particle.config.depthDarkening, 0, 1) : 1;
        int red = Math.round((color >> 16 & 255) * light);
        int green = Math.round((color >> 8 & 255) * light);
        int blue = Math.round((color & 255) * light);
        int alpha = Math.round(Mth.clamp(particle.getCurrentAlpha(), 0, 1) * 255);
        float half = particle.getCurrentSize() * 0.5F;
        var uv = particle.getCurrentFrameUV();
        buffer.vertex(matrix, -half, half, 0).uv(uv.u1, uv.v2).color(red, green, blue, alpha).endVertex();
        buffer.vertex(matrix, half, half, 0).uv(uv.u2, uv.v2).color(red, green, blue, alpha).endVertex();
        buffer.vertex(matrix, half, -half, 0).uv(uv.u2, uv.v1).color(red, green, blue, alpha).endVertex();
        buffer.vertex(matrix, -half, -half, 0).uv(uv.u1, uv.v1).color(red, green, blue, alpha).endVertex();
    }
}
