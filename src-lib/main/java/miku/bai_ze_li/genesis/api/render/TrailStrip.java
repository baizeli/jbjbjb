package miku.bai_ze_li.genesis.api.render;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import miku.bai_ze_li.genesis.api.render.shader.GenesisShaderCompat;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.List;

/** Geometry shared by the base and overlay passes of a single trail. */
final class TrailStrip {
    private static final int PLANES = 2;
    private static final int SUBDIVISIONS = 5;
    private final List<Vec3> positions;
    private final List<Vec3[]> perpendiculars;
    private final TrailRenderStyle style;
    private final float time;
    private final int entityId;
    private final Edge first = new Edge();
    private final Edge second = new Edge();

    TrailStrip(List<Vec3> positions, TrailRenderStyle style, float time, int entityId) {
        this.positions = positions;
        this.perpendiculars = TrailHelp.calculatePerpendicularSets(TrailHelp.calculateSmoothDirections(positions), PLANES);
        this.style = style;
        this.time = time;
        this.entityId = entityId;
    }

    void draw(PoseStack.Pose pose, VertexConsumer vertices, boolean shadow) {
        // Oculus extends NEW_ENTITY with extra IDs. Its packed writer does not preserve all three.
        boolean packed = vertices.getClass() == BufferBuilder.class && !GenesisShaderCompat.IRIS_SETUP;
        Vector3f normal = pose.normal().transform(new Vector3f(0, 1, 0));
        int last = positions.size() - 1;
        float taper = style.headless() ? 0.18F : 0.05F;
        for (int plane = 0; plane < PLANES; plane++) {
            for (int i = 0; i < last; i++) {
                Vec3 a = positions.get(i);
                Vec3 b = positions.get(i + 1);
                Vec3 start = perpendiculars.get(i)[plane];
                Vec3 end = perpendiculars.get(i + 1)[plane];
                float u0 = (float) i / last;
                float u1 = (float) (i + 1) / last;
                Edge left = first;
                Edge right = second;
                // Keep segment endpoints independent to preserve interpolation at sharp turns.
                for (int step = 0; step <= SUBDIVISIONS; step++) {
                    float t = (float) step / SUBDIVISIONS;
                    float u = Mth.lerp(t, u0, u1);
                    float width = TrailHelp.calculateTrailWidth(u, taper, style.width());
                    right.sample(pose.pose(), a, b, start, end, t, width);
                    right.u = u;
                    right.alpha = TrailHelp.calculateAlpha(u, shadow) * style.alphaMultiplier();
                    style.writeColor(u, time, entityId, right.rgb);
                    if (step > 0) {
                        left.emit(vertices, normal, packed, false);
                        right.emit(vertices, normal, packed, false);
                        right.emit(vertices, normal, packed, true);
                        left.emit(vertices, normal, packed, true);
                    }
                    Edge swap = left;
                    left = right;
                    right = swap;
                }
            }
        }
    }

    /** Two edges per draw replace the temporary vectors and colors of every quad. */
    private static final class Edge {
        private final float[] rgb = new float[3];
        private float u, alpha;
        private final Vector4f top = new Vector4f();
        private final Vector4f bottom = new Vector4f();

        void sample(Matrix4f matrix, Vec3 a, Vec3 b, Vec3 start, Vec3 end, float t, float width) {
            double x = Mth.lerp(t, a.x, b.x);
            double y = Mth.lerp(t, a.y, b.y);
            double z = Mth.lerp(t, a.z, b.z);
            double dx = Mth.lerp(t, start.x, end.x);
            double dy = Mth.lerp(t, start.y, end.y);
            double dz = Mth.lerp(t, start.z, end.z);
            double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
            // Match Vec3.normalize() even for duplicate positions and opposite directions.
            if (length < 1.0E-4D) {
                dx = dy = dz = 0.0D;
            } else {
                dx = dx / length * width;
                dy = dy / length * width;
                dz = dz / length * width;
            }
            matrix.transform(top.set((float) (x + dx), (float) (y + dy), (float) (z + dz), 1));
            matrix.transform(bottom.set((float) (x - dx), (float) (y - dy), (float) (z - dz), 1));
        }

        void emit(VertexConsumer vertices, Vector3f normal, boolean packed, boolean upper) {
            Vector4f p = upper ? top : bottom;
            float v = upper ? 1.0F : 0.0F;
            if (packed) {
                vertices.vertex(p.x, p.y, p.z, rgb[0], rgb[1], rgb[2], alpha, u, v,
                        OverlayTexture.NO_OVERLAY, LightTexture.FULL_BRIGHT, normal.x, normal.y, normal.z);
            } else {
                vertices.vertex(p.x, p.y, p.z).color(rgb[0], rgb[1], rgb[2], alpha).uv(u, v)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                        .normal(normal.x, normal.y, normal.z).endVertex();
            }
        }
    }
}
