package miku.bai_ze_li.genesis.api.render.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class MithrilMeleeSlashEffect {
    public static final ResourceLocation TRAIL_9 = MeleeTrailResources.TRAIL_9;
    public static final ResourceLocation TRAIL_6 = MeleeTrailResources.TRAIL_6;
    public static final ResourceLocation COLOR_7 = MeleeTrailResources.COLOR_7;
    private static final int SEGMENTS = 28;

    private MithrilMeleeSlashEffect() {
    }

    public static ResourceLocation texture() {
        return TRAIL_9;
    }

    public static void render(PoseStack poseStack, MultiBufferSource bufferSource, float age, float lifetime,
                              float yaw, float pitch, int stage, int argbColor, boolean shaderCompatibleMode) {
        float progress = Mth.clamp(age / lifetime, 0.0F, 1.0F);
        float fade = 1.0F - smoothStep(0.58F, 1.0F, progress);
        float reveal = smoothStep(0.0F, 0.22F, progress);
        float alpha = (((argbColor >>> 24) & 0xFF) / 255.0F) * fade * reveal * 0.78F;
        if (alpha <= 0.01F) {
            return;
        }

        float red = ((argbColor >>> 16) & 0xFF) / 255.0F;
        float green = ((argbColor >>> 8) & 0xFF) / 255.0F;
        float blue = (argbColor & 0xFF) / 255.0F;
        float startDeg = startAngle(stage);
        float endDeg = endAngle(stage);
        float sweep = Mth.lerp(smoothStep(0.0F, 1.0F, progress), startDeg, endDeg);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(-pitch * 0.35F + planeRotX(stage)));
        poseStack.mulPose(Axis.YP.rotationDegrees(planeRotY(stage)));
        poseStack.mulPose(Axis.ZP.rotationDegrees(planeRotZ(stage)));

        VertexConsumer buffer = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(stage == 2 ? TRAIL_6 : TRAIL_9));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        float innerRadius = stage == 2 ? 1.9F : 1.35F;
        float outerRadius = stage == 2 ? 4.8F : 3.4F;
        float visibleStart = Mth.lerp(0.58F, startDeg, sweep);
        renderArc(buffer, matrix, normal, visibleStart, sweep, innerRadius, outerRadius, red, green, blue, alpha,
                shaderCompatibleMode);

        poseStack.popPose();
    }

    private static void renderArc(VertexConsumer buffer, Matrix4f matrix, Matrix3f normal, float startDeg, float endDeg,
                                  float innerRadius, float outerRadius, float red, float green, float blue,
                                  float alpha, boolean shaderCompatibleMode) {
        float arcLength = Math.abs(endDeg - startDeg);
        if (arcLength < 1.0F) {
            return;
        }
        float coreBoost = shaderCompatibleMode ? 0.92F : 1.12F;
        for (int i = 0; i < SEGMENTS; i++) {
            float t0 = i / (float) SEGMENTS;
            float t1 = (i + 1) / (float) SEGMENTS;
            float angle0 = (float) Math.toRadians(Mth.lerp(t0, startDeg, endDeg));
            float angle1 = (float) Math.toRadians(Mth.lerp(t1, startDeg, endDeg));
            float a0 = alpha * Mth.sin(t0 * Mth.PI);
            float a1 = alpha * Mth.sin(t1 * Mth.PI);

            vertex(buffer, matrix, normal, angle0, innerRadius, t0, 0.0F, red, green, blue, a0 * 0.42F);
            vertex(buffer, matrix, normal, angle0, outerRadius, t0, 1.0F, red * coreBoost, green * coreBoost, blue * coreBoost, a0);
            vertex(buffer, matrix, normal, angle1, outerRadius, t1, 1.0F, red * coreBoost, green * coreBoost, blue * coreBoost, a1);
            vertex(buffer, matrix, normal, angle0, innerRadius, t0, 0.0F, red, green, blue, a0 * 0.42F);
            vertex(buffer, matrix, normal, angle1, outerRadius, t1, 1.0F, red * coreBoost, green * coreBoost, blue * coreBoost, a1);
            vertex(buffer, matrix, normal, angle1, innerRadius, t1, 0.0F, red, green, blue, a1 * 0.42F);
        }
    }

    private static void vertex(VertexConsumer buffer, Matrix4f matrix, Matrix3f normal, float angle, float radius,
                               float u, float v, float red, float green, float blue, float alpha) {
        float x = Mth.cos(angle) * radius;
        float y = Mth.sin(angle) * radius;
        buffer.vertex(matrix, x, y, 0.0F)
                .color(Mth.clamp(red, 0.0F, 1.0F), Mth.clamp(green, 0.0F, 1.0F), Mth.clamp(blue, 0.0F, 1.0F), Mth.clamp(alpha, 0.0F, 1.0F))
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(normal, 0.0F, 0.0F, 1.0F)
                .endVertex();
    }

    private static float startAngle(int stage) {
        return switch (stage) {
            case 1 -> 90.0F;
            case 2 -> 250.0F;
            default -> 0.0F;
        };
    }

    private static float endAngle(int stage) {
        return switch (stage) {
            case 1 -> 300.0F;
            case 2 -> 0.0F;
            default -> 215.0F;
        };
    }

    private static float planeRotX(int stage) {
        return stage == 2 ? -45.0F : 0.0F;
    }

    private static float planeRotY(int stage) {
        return 90.0F;
    }

    private static float planeRotZ(int stage) {
        return switch (stage) {
            case 1 -> -40.0F;
            case 2 -> 75.0F;
            default -> 75.0F;
        };
    }

    private static float smoothStep(float edge0, float edge1, float value) {
        float t = Mth.clamp((value - edge0) / (edge1 - edge0), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }
}
