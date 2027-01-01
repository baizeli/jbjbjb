package miku.bai_ze_li.genesis.api.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public final class TrailRenderApi {
    private static final float CONE_LENGTH = 1.9F;
    private static final int CONE_SIDES = 8;

    private TrailRenderApi() {
    }

    public static void renderTrail(List<Vec3> worldPositions, PoseStack poseStack, MultiBufferSource buffer,
                                   TrailRenderStyle style, float time, int entityId) {
        if (worldPositions.size() < 3) {
            return;
        }

        int last = worldPositions.size() - 1;
        Vec3 renderOrigin = worldPositions.get(last);
        List<Vec3> relativePositions = new ArrayList<>(last);
        for (int i = 1; i <= last; i++) {
            relativePositions.add(worldPositions.get(i).subtract(renderOrigin));
        }

        TrailStrip strip = new TrailStrip(relativePositions, style, time, entityId);
        strip.draw(poseStack.last(), buffer.getBuffer(renderType(style, style.texture())), false);
        ResourceLocation overlay = style.overlayTexture();
        if (overlay != null) {
            strip.draw(poseStack.last(), buffer.getBuffer(renderType(style, overlay)), true);
        }

        if (!style.headless() && style.coneTexture() != null) {
            renderTrailCone(relativePositions, poseStack, buffer, style, time, false, entityId);
            renderTrailCone(relativePositions, poseStack, buffer, style, time, true, entityId);
        }
    }

    private static RenderType renderType(TrailRenderStyle style, ResourceLocation texture) {
        if (style.renderTypeProvider() != null) {
            return style.renderTypeProvider().renderType(style, texture);
        }
        return style.emissive() ? RenderType.entityTranslucentEmissive(texture) : RenderType.entityTranslucent(texture);
    }

    private static void renderTrailCone(List<Vec3> positions, PoseStack poseStack, MultiBufferSource buffer,
                                        TrailRenderStyle style, float time, boolean inner, int entityId) {
        ResourceLocation coneTexture = style.coneTexture();
        if (coneTexture == null || positions.size() < 2) {
            return;
        }

        float coneBaseRadius = 0.8F * style.width();
        float scale = inner ? coneBaseRadius : coneBaseRadius + 0.5F;
        float length = inner ? CONE_LENGTH : CONE_LENGTH + 0.2F;
        int sides = inner ? CONE_SIDES : 32;
        VertexConsumer consumer = buffer.getBuffer(renderType(style, coneTexture));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();

        Vec3 headPos = positions.get(positions.size() - 1);
        Vec3 neckPos = positions.get(positions.size() - 2);
        Vec3 bodyPos = positions.size() > 2 ? positions.get(positions.size() - 3) : neckPos;
        Vec3 direction = headPos.subtract(neckPos).normalize();
        if (direction.lengthSqr() < 0.001D) {
            direction = neckPos.subtract(bodyPos).normalize();
        }
        if (direction.lengthSqr() < 0.001D) {
            direction = new Vec3(0.0D, 0.0D, 1.0D);
        }

        Vec3 coneTop = headPos.add(direction.scale(length * 0.3F));
        Vec3 coneBottom = headPos.subtract(direction.scale(length * 0.7F));
        Vec3 perpendicular1 = TrailHelp.calculatePerpendicular(direction);
        Vec3 perpendicular2 = direction.cross(perpendicular1).normalize();

        renderConeGeometry(consumer, matrix, normal, coneTop, coneBottom, perpendicular1, perpendicular2,
                time, scale, sides, style, entityId);

    }

    private static void renderConeGeometry(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal, Vec3 top,
                                           Vec3 bottom, Vec3 perp1, Vec3 perp2, float time, float scale,
                                           int sides, TrailRenderStyle style, int entityId) {
        Vec3[] bottomVertices = new Vec3[sides];
        for (int i = 0; i < sides; i++) {
            float angle = (float) (i * 2.0D * Math.PI / sides);
            Vec3 offset = perp1.scale(Math.cos(angle) * scale).add(perp2.scale(Math.sin(angle) * scale));
            bottomVertices[i] = bottom.add(offset);
        }

        float[] topColor = style.color(1.0F, time, entityId);
        float[] bottomColor = style.color(0.7F, time, entityId);
        for (int i = 0; i < sides; i++) {
            int next = (i + 1) % sides;

            TrailHelp.addVertexWithColor(consumer, matrix, normal, top, topColor, 1.0F, 0.5F, 1.0F, LightTexture.FULL_BRIGHT);
            TrailHelp.addVertexWithColor(consumer, matrix, normal, bottomVertices[i], bottomColor, 0.0F, (float) i / sides, 0.0F, LightTexture.FULL_BRIGHT);
            TrailHelp.addVertexWithColor(consumer, matrix, normal, bottomVertices[next], bottomColor, 0.0F, (float) next / sides, 0.0F, LightTexture.FULL_BRIGHT);
        }
    }
}

