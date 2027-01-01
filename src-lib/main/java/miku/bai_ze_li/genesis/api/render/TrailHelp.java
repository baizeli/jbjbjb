package miku.bai_ze_li.genesis.api.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public final class TrailHelp {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Vec3 RIGHT = new Vec3(1, 0, 0);

    private TrailHelp() {
    }

    public static float calculateTrailWidth(float progress, float gsStartPos, float trailWidth) {
        float baseWidth = trailWidth * Math.max(0.01f, progress);
        if (progress >= 1.0f - gsStartPos && gsStartPos != 0.0f) {
            float headProgress = (progress - (1.0f - gsStartPos)) / 0.05f;
            float narrowFactor = 1.0f - smoothStep(headProgress);
            baseWidth *= Math.max(narrowFactor, 0.01f);
        }
        return baseWidth;
    }

    private static float smoothStep(float t) {
        t = Mth.clamp(t, 0.0f, 1.0f);
        return t * t * (3.0f - 2.0f * t);
    }

    public static float calculateAlpha(float progress, boolean isShadow) {
        if (progress > 0.3f) {
            return isShadow ? 0.3f : 0.8f;
        } else {
            float fade = progress / 0.3f;
            return fade * (isShadow ? 0.3f : 0.8f);
        }
    }

    public static List<Vec3[]> calculatePerpendicularSets(List<Vec3> directions, int planeCount) {
        List<Vec3[]> result = new ArrayList<>(directions.size());
        for (Vec3 dir : directions) {
            Vec3[] perps = new Vec3[planeCount];
            Vec3 ref = Math.abs(dir.y) > 0.99 ? RIGHT : UP;
            Vec3 perp1 = ref.cross(dir).normalize();
            Vec3 perp2 = dir.cross(perp1).normalize();
            for (int p = 0; p < planeCount; p++) {
                double angle = p * Math.PI / planeCount;
                double cos = Math.cos(angle);
                double sin = Math.sin(angle);
                perps[p] = perp1.scale(cos).add(perp2.scale(sin)).normalize();
            }
            result.add(perps);
        }
        return result;
    }

    public static List<Vec3> calculateSmoothDirections(List<Vec3> positions) {
        int last = positions.size() - 1;
        List<Vec3> directions = new ArrayList<>(positions.size());
        if (last < 1) return directions;
        Vec3 previous = positions.get(1).subtract(positions.get(0)).normalize();
        directions.add(previous);
        for (int i = 1; i < last; i++) {
            Vec3 next = positions.get(i + 1).subtract(positions.get(i)).normalize();
            Vec3 sum = previous.add(next);
            directions.add(sum.lengthSqr() < 0.001 ? previous : sum.normalize());
            previous = next;
        }
        directions.add(previous);
        return directions;
    }

    public static float[] interpolateGradientColor(float position, List<Integer> colors) {
        float[] rgb = new float[3];
        interpolateGradientColor(position, colors, rgb);
        return rgb;
    }

    public static void interpolateGradientColor(float position, List<Integer> colors, float[] rgb) {
        int last = colors.size() - 1;
        if (last <= 0) {
            int color = last == 0 ? colors.get(0) : 0xFFFFFF;
            for (int i = 0; i < 3; i++) rgb[i] = channel(color, i);
            return;
        }
        float scaled = position * last;
        int index = (int) Math.floor(scaled);
        float fraction = scaled - index;
        index = Mth.clamp(index, 0, last - 1);
        int from = colors.get(index);
        int to = colors.get(index + 1);
        for (int i = 0; i < 3; i++) {
            rgb[i] = Mth.lerp(fraction, channel(from, i), channel(to, i));
        }
    }

    private static float channel(int color, int index) {
        return (color >>> (16 - index * 8) & 255) / 255.0F;
    }

    public static Vec3 calculatePerpendicular(Vec3 dir) {
        Vec3 perp = dir.cross(UP);
        if (perp.lengthSqr() < 0.001) perp = dir.cross(RIGHT);
        return perp.normalize();
    }

    public static void addVertexWithColor(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal,
                                          Vec3 pos, float[] color, float alpha, float u, float v, int packedLight) {
        consumer.vertex(matrix, (float) pos.x, (float) pos.y, (float) pos.z)
                .color(color[0], color[1], color[2], alpha)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(packedLight)
                .normal(normal, 0.0f, 1.0f, 0.0f)
                .endVertex();
    }
}