package miku.united_as_one.genesis.client.render.entity.mithril;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import miku.united_as_one.genesis.client.render.trail.TrailRender;
import miku.united_as_one.genesis.combat.meleeproj.MeleeProjResources;
import miku.united_as_one.genesis.content.entity.effect.MithrilMeleeSlashEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class MithrilMeleeSlashRenderer extends EntityRenderer<MithrilMeleeSlashEntity> {
    private static final int SEGMENTS = 28;
    private static final float[] PROFILE = new float[SEGMENTS + 1];

    static {
        for (int i = 0; i <= SEGMENTS; i++) PROFILE[i] = Mth.sin(i / (float) SEGMENTS * Mth.PI);
    }

    private record Arc(float start, float end, float tilt, float roll, float inner, float outer,
                       ResourceLocation texture) {}

    private static final Arc FIRST = new Arc(0, 215, 0, 75, 1.35F, 3.4F, MeleeProjResources.TRAIL_9);
    private static final Arc SECOND = new Arc(90, 300, 0, -40, 1.35F, 3.4F, MeleeProjResources.TRAIL_9);
    private static final Arc FINAL = new Arc(250, 0, -45, 75, 1.9F, 4.8F, MeleeProjResources.TRAIL_6);

    public MithrilMeleeSlashRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(@NotNull MithrilMeleeSlashEntity entity, float entityYaw, float partialTicks,
                       @NotNull PoseStack poseStack, @NotNull MultiBufferSource bufferSource, int packedLight) {
        if (!TrailRender.shouldDeferWorldEffects()) {
            renderSlash(entity, partialTicks, poseStack, bufferSource, false);
        }
        super.render(entity, entityYaw, partialTicks, poseStack, bufferSource, packedLight);
    }

    public static void renderSlash(MithrilMeleeSlashEntity entity, float partialTicks, PoseStack poseStack,
                                   MultiBufferSource bufferSource, boolean shaderCompatibleMode) {
        draw(
                poseStack,
                bufferSource,
                entity.getAge(partialTicks),
                MithrilMeleeSlashEntity.LIFE_TIME,
                entity.getYRot(),
                entity.getXRot(),
                entity.getStage(),
                entity.getColor(),
                shaderCompatibleMode
        );
    }

    @Override
    public boolean shouldRender(@NotNull MithrilMeleeSlashEntity entity, @NotNull Frustum frustum,
                                double cameraX, double cameraY, double cameraZ) {
        return frustum.isVisible(entity.getBoundingBox().inflate(6.0D));
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull MithrilMeleeSlashEntity entity) {
        return MeleeProjResources.TRAIL_9;
    }

    static void draw(PoseStack poseStack, MultiBufferSource bufferSource, float age, float lifetime,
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
        Arc arc = switch (stage) {
            case 1 -> SECOND;
            case 2 -> FINAL;
            default -> FIRST;
        };
        float sweep = Mth.lerp(smoothStep(0, 1, progress), arc.start, arc.end);
        float visibleStart = Mth.lerp(0.58F, arc.start, sweep);
        if (Math.abs(sweep - visibleStart) < 1.0F) return;

        poseStack.pushPose();
        try {
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(-pitch * 0.35F + arc.tilt));
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(arc.roll));
            var buffer = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(arc.texture));
            var pose = poseStack.last();
            renderArc(buffer, pose.pose(), pose.normal(), visibleStart, sweep, arc.inner, arc.outer,
                    red, green, blue, alpha, shaderCompatibleMode);
        } finally {
            poseStack.popPose();
        }
    }

    private static void renderArc(VertexConsumer buffer, Matrix4f matrix, Matrix3f normal, float startDeg, float endDeg,
                                  float innerRadius, float outerRadius, float red, float green, float blue,
                                  float alpha, boolean shaderCompatibleMode) {
        float coreBoost = shaderCompatibleMode ? 0.92F : 1.12F;
        float angle = (float) Math.toRadians(Mth.lerp(0.0F, startDeg, endDeg));
        float cos0 = Mth.cos(angle), sin0 = Mth.sin(angle);
        float t0 = 0, a0 = alpha * PROFILE[0];
        for (int i = 1; i <= SEGMENTS; i++) {
            float t1 = i / (float) SEGMENTS;
            float a1 = alpha * PROFILE[i];
            angle = (float) Math.toRadians(Mth.lerp(t1, startDeg, endDeg));
            float cos1 = Mth.cos(angle), sin1 = Mth.sin(angle);
            vertex(buffer, matrix, normal, cos0, sin0, innerRadius, t0, 0.0F, red, green, blue, a0 * 0.42F);
            vertex(buffer, matrix, normal, cos0, sin0, outerRadius, t0, 1.0F, red * coreBoost, green * coreBoost, blue * coreBoost, a0);
            vertex(buffer, matrix, normal, cos1, sin1, outerRadius, t1, 1.0F, red * coreBoost, green * coreBoost, blue * coreBoost, a1);
            vertex(buffer, matrix, normal, cos0, sin0, innerRadius, t0, 0.0F, red, green, blue, a0 * 0.42F);
            vertex(buffer, matrix, normal, cos1, sin1, outerRadius, t1, 1.0F, red * coreBoost, green * coreBoost, blue * coreBoost, a1);
            vertex(buffer, matrix, normal, cos1, sin1, innerRadius, t1, 0.0F, red, green, blue, a1 * 0.42F);
            cos0 = cos1;
            sin0 = sin1;
            t0 = t1;
            a0 = a1;
        }
    }

    private static void vertex(VertexConsumer buffer, Matrix4f matrix, Matrix3f normal, float cos, float sin, float radius,
                               float u, float v, float red, float green, float blue, float alpha) {
        float x = cos * radius;
        float y = sin * radius;
        buffer.vertex(matrix, x, y, 0.0F)
                .color(Mth.clamp(red, 0.0F, 1.0F), Mth.clamp(green, 0.0F, 1.0F), Mth.clamp(blue, 0.0F, 1.0F), Mth.clamp(alpha, 0.0F, 1.0F))
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(normal, 0.0F, 0.0F, 1.0F)
                .endVertex();
    }

    private static float smoothStep(float edge0, float edge1, float value) {
        float t = Mth.clamp((value - edge0) / (edge1 - edge0), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }
}
