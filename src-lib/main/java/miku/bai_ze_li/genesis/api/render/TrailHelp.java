package miku.bai_ze_li.genesis.api.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ObjIntConsumer;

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
        for (Vec3 direction : directions) {
            Vec3[] axes = new Vec3[planeCount];
            Vec3 side = sideAxis(direction);
            Vec3 up = direction.cross(side).normalize();
            for (int plane = 0; plane < planeCount; plane++) {
                axes[plane] = rotateAxis(side, up, plane * Math.PI / planeCount);
            }
            result.add(axes);
        }
        return result;
    }

    // Group by draw order, without a direction list or a separate array per point.
    static Vec3[][] crossedAxes(List<Vec3> positions) {
        Vec3[][] axes = new Vec3[2][positions.size()];
        forEachDirection(positions, (direction, index) -> {
            Vec3 side = sideAxis(direction);
            Vec3 up = direction.cross(side).normalize();
            axes[0][index] = rotateAxis(side, up, 0);
            axes[1][index] = rotateAxis(side, up, Math.PI / 2);
        });
        return axes;
    }

    private static Vec3 sideAxis(Vec3 direction) {
        Vec3 reference = Math.abs(direction.y) > 0.99 ? RIGHT : UP;
        return reference.cross(direction).normalize();
    }

    private static Vec3 rotateAxis(Vec3 side, Vec3 up, double angle) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        return new Vec3(side.x * cos + up.x * sin, side.y * cos + up.y * sin, side.z * cos + up.z * sin).normalize();
    }

    public static List<Vec3> calculateSmoothDirections(List<Vec3> positions) {
        List<Vec3> directions = new ArrayList<>(positions.size());
        forEachDirection(positions, (direction, index) -> directions.add(direction));
        return directions;
    }

    private static void forEachDirection(List<Vec3> positions, ObjIntConsumer<Vec3> output) {
        int last = positions.size() - 1;
        if (last < 1) return;
        Vec3 previous = positions.get(1).subtract(positions.get(0)).normalize();
        output.accept(previous, 0);
        for (int i = 1; i < last; i++) {
            Vec3 next = positions.get(i + 1).subtract(positions.get(i)).normalize();
            Vec3 sum = previous.add(next);
            output.accept(sum.lengthSqr() < 0.001 ? previous : sum.normalize(), i);
            previous = next;
        }
        output.accept(previous, last);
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