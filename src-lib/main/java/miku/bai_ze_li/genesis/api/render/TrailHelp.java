package miku.bai_ze_li.genesis.api.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3d;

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
        Basis basis = new Basis();
        for (Vec3 direction : directions) {
            Vec3[] axes = new Vec3[planeCount];
            basis.set(direction.x, direction.y, direction.z);
            for (int plane = 0; plane < planeCount; plane++) {
                axes[plane] = basis.axis(plane * Math.PI / planeCount);
            }
            result.add(axes);
        }
        return result;
    }

    // Group by draw order, without a direction list or a separate array per point.
    static Vec3[][] crossedAxes(List<Vec3> positions) {
        Vec3[][] axes = new Vec3[2][positions.size()];
        Basis basis = new Basis();
        forEachDirection(positions, (direction, index) -> {
            basis.set(direction.x, direction.y, direction.z);
            axes[0][index] = basis.axis(0);
            axes[1][index] = basis.axis(Math.PI / 2);
        });
        return axes;
    }

    public static List<Vec3> calculateSmoothDirections(List<Vec3> positions) {
        List<Vec3> directions = new ArrayList<>(positions.size());
        forEachDirection(positions, (v, index) -> directions.add(new Vec3(v.x, v.y, v.z)));
        return directions;
    }

    // Only immutable results escape. Scratch vectors belong to this draw, including nested render calls.
    private static void forEachDirection(List<Vec3> positions, ObjIntConsumer<Vector3d> output) {
        int last = positions.size() - 1;
        if (last < 1) return;
        Vector3d previous = new Vector3d();
        Vector3d next = new Vector3d();
        Vector3d sum = new Vector3d();
        Vec3 from = positions.get(0);
        for (int i = 0; i < last; i++) {
            Vec3 to = positions.get(i + 1);
            normalize(next.set(to.x - from.x, to.y - from.y, to.z - from.z));
            if (i == 0) {
                output.accept(next, i);
            } else {
                previous.add(next, sum);
                output.accept(lengthSquared(sum) < 0.001 ? previous : normalize(sum), i);
            }
            previous.set(next);
            from = to;
        }
        output.accept(previous, last);
    }

    private static double lengthSquared(Vector3d v) {
        return v.x * v.x + v.y * v.y + v.z * v.z;
    }

    // Match Vec3.normalize exactly, including zero-length segments and component-wise division.
    private static Vector3d normalize(Vector3d v) {
        double length = Math.sqrt(lengthSquared(v));
        return length < 1.0E-4 ? v.zero() : v.set(v.x / length, v.y / length, v.z / length);
    }

    private static final class Basis {
        private final Vector3d side = new Vector3d();
        private final Vector3d up = new Vector3d();
        private final Vector3d result = new Vector3d();

        void set(double x, double y, double z) {
            Vec3 ref = Math.abs(y) > 0.99 ? RIGHT : UP;
            normalize(side.set(ref.y * z - ref.z * y, ref.z * x - ref.x * z, ref.x * y - ref.y * x));
            normalize(up.set(y * side.z - z * side.y, z * side.x - x * side.z, x * side.y - y * side.x));
        }

        Vec3 axis(double angle) {
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            normalize(result.set(side.x * cos + up.x * sin, side.y * cos + up.y * sin, side.z * cos + up.z * sin));
            return new Vec3(result.x, result.y, result.z);
        }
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