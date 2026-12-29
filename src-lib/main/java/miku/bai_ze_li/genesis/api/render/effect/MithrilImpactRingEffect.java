package miku.bai_ze_li.genesis.api.render.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import miku.bai_ze_li.genesis.api.render.shader.GenesisRenderType;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public final class MithrilImpactRingEffect {
    private static final int SEGMENTS = 64;
    public static final ResourceLocation TEXTURE = new ResourceLocation("minecraft", "textures/misc/forcefield.png");

    private MithrilImpactRingEffect() {
    }

    public static ResourceLocation texture() {
        return TEXTURE;
    }

    public static void render(PoseStack poseStack, MultiBufferSource bufferSource, float age, float lifetime,
                              float radius, int argbColor) {
        float progress = Mth.clamp(age / lifetime, 0.0F, 1.0F);
        float fade = 1.0F - progress;
        float eased = 1.0F - fade * fade * fade;
        float alpha = ((argbColor >>> 24) & 0xFF) / 255.0F;
        alpha = Mth.clamp(alpha * 0.46F * fade * fade, 0.0F, 0.46F);
        if (alpha <= 0.01F) {
            return;
        }

        int red = (argbColor >>> 16) & 0xFF;
        int green = (argbColor >>> 8) & 0xFF;
        int blue = argbColor & 0xFF;
        int alphaByte = Mth.clamp((int) (alpha * 255.0F), 0, 255);

        VertexConsumer buffer = bufferSource.getBuffer(GenesisRenderType.shockwaveSphere);
        Matrix4f pose = poseStack.last().pose();
        float outerRadius = Mth.lerp(eased, radius * 0.18F, radius);
        float innerRadius = Math.max(0.02F, outerRadius - Mth.lerp(progress, 0.18F, 0.42F));
        renderRing(buffer, pose, innerRadius, outerRadius, red, green, blue, alphaByte);
        renderRing(buffer, pose, outerRadius * 0.46F, outerRadius * 0.52F, red, green, blue,
                Mth.clamp((int) (alphaByte * 0.55F), 0, 255));
    }

    private static void renderRing(VertexConsumer buffer, Matrix4f pose, float innerRadius, float outerRadius,
                                   int red, int green, int blue, int alpha) {
        for (int i = 0; i < SEGMENTS; i++) {
            float angle0 = Mth.TWO_PI * i / SEGMENTS;
            float angle1 = Mth.TWO_PI * (i + 1) / SEGMENTS;
            ringVertex(buffer, pose, innerRadius, angle0, red, green, blue, alpha);
            ringVertex(buffer, pose, outerRadius, angle0, red, green, blue, alpha);
            ringVertex(buffer, pose, outerRadius, angle1, red, green, blue, alpha);

            ringVertex(buffer, pose, innerRadius, angle0, red, green, blue, alpha);
            ringVertex(buffer, pose, outerRadius, angle1, red, green, blue, alpha);
            ringVertex(buffer, pose, innerRadius, angle1, red, green, blue, alpha);
        }
    }

    private static void ringVertex(VertexConsumer buffer, Matrix4f pose, float radius, float angle,
                                   int red, int green, int blue, int alpha) {
        float x = Mth.cos(angle) * radius;
        float z = Mth.sin(angle) * radius;
        buffer.vertex(pose, x, 0.0F, z).color(red, green, blue, alpha).endVertex();
    }
}
