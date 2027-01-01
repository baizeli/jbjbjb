package miku.united_as_one.genesis.client.render.entity.mithril;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import miku.bai_ze_li.genesis.api.render.shader.GenesisRenderType;
import miku.united_as_one.genesis.content.entity.effect.MithrilImpactRingEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

public final class MithrilImpactRingRenderer extends EntityRenderer<MithrilImpactRingEntity> {
    private static final int SEGMENTS = 64;
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/forcefield.png");
    private static final float[] COS = new float[SEGMENTS + 1];
    private static final float[] SIN = new float[SEGMENTS + 1];

    static {
        for (int i = 0; i <= SEGMENTS; i++) {
            float angle = Mth.TWO_PI * i / SEGMENTS;
            COS[i] = Mth.cos(angle);
            SIN[i] = Mth.sin(angle);
        }
    }

    public MithrilImpactRingRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(@NotNull MithrilImpactRingEntity entity, float entityYaw, float partialTicks,
                       @NotNull PoseStack poseStack, @NotNull MultiBufferSource bufferSource, int packedLight) {
        draw(
                poseStack,
                bufferSource,
                entity.getAge(partialTicks),
                MithrilImpactRingEntity.LIFE_TIME,
                entity.getRadius(),
                entity.getColor()
        );
        super.render(entity, entityYaw, partialTicks, poseStack, bufferSource, packedLight);
    }

    @Override
    public boolean shouldRender(@NotNull MithrilImpactRingEntity entity, @NotNull Frustum frustum,
                                double cameraX, double cameraY, double cameraZ) {
        return frustum.isVisible(entity.getBoundingBox().inflate(entity.getRadius()));
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull MithrilImpactRingEntity entity) {
        return TEXTURE;
    }

    static void draw(PoseStack poseStack, MultiBufferSource bufferSource, float age, float lifetime,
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
            ringVertex(buffer, pose, innerRadius, i, red, green, blue, alpha);
            ringVertex(buffer, pose, outerRadius, i, red, green, blue, alpha);
            ringVertex(buffer, pose, outerRadius, i + 1, red, green, blue, alpha);

            ringVertex(buffer, pose, innerRadius, i, red, green, blue, alpha);
            ringVertex(buffer, pose, outerRadius, i + 1, red, green, blue, alpha);
            ringVertex(buffer, pose, innerRadius, i + 1, red, green, blue, alpha);
        }
    }

    private static void ringVertex(VertexConsumer buffer, Matrix4f pose, float radius, int index,
                                   int red, int green, int blue, int alpha) {
        float x = COS[index] * radius;
        float z = SIN[index] * radius;
        buffer.vertex(pose, x, 0.0F, z).color(red, green, blue, alpha).endVertex();
    }
}
