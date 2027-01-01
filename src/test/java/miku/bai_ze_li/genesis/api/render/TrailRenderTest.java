package miku.bai_ze_li.genesis.api.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TrailRenderTest {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("test", "trail");

    @Test
    void crossedPlanesShareSeamsAndRetainOverlayAndConeOrder() {
        var output = new RecordingVertices() {
            @Override public VertexConsumer overlayCoords(int u, int v) {
                assertEquals(0, u);
                assertEquals(10, v);
                return this;
            }
            @Override public VertexConsumer uv2(int u, int v) {
                assertEquals(240, u);
                assertEquals(240, v);
                return this;
            }
            @Override public VertexConsumer normal(float x, float y, float z) {
                assertEquals(0.0F, x);
                assertEquals(1.0F, y);
                assertEquals(0.0F, z);
                return this;
            }
        };
        TrailRenderStyle style = TrailRenderStyle.builder(TEXTURE, (u, time, id, rgb) -> {
            rgb[0] = u;
            rgb[1] = time;
            rgb[2] = id;
        }).overlayTexture(TEXTURE).coneTexture(TEXTURE).renderTypeProvider((s, texture) -> null).build();
        Vec3 a = new Vec3(8, 4, -1);
        var path = List.of(Vec3.ZERO, a, a, a.add(0, 2, 0), a);
        PoseStack stack = new PoseStack();
        TrailRenderApi.renderTrail(path.subList(0, 2), stack, ignored -> output, style, 0.5F, 1);
        assertTrue(output.vertices.isEmpty());
        TrailRenderApi.renderTrail(path, stack, ignored -> output, style, 0.5F, 1);
        assertTrue(stack.clear());
        int plane = 3 * 5 * 4;
        assertEquals(plane * 4 + (32 + 8) * 3, output.vertices.size());
        for (int start = 0; start < plane * 4; start += 20) {
            for (int p = start + 4; p < start + 20; p += 4) {
                assertEquals(output.vertices.get(p - 3), output.vertices.get(p));
                assertEquals(output.vertices.get(p - 2), output.vertices.get(p + 3));
            }
        }
        assertEquals(0xFF7FFFCC, output.vertices.get(plane - 2).rgba());
        assertEquals(0xFF7FFF4C, output.vertices.get(plane * 4 - 2).rgba());
        for (var v : output.vertices) {
            assertTrue(Double.isFinite(v.x()) && Double.isFinite(v.y()) && Double.isFinite(v.z()));
        }
    }

    @Test
    void transformedTrailKeepsTheSameNormalsAndSharedVertices() {
        var stack = new PoseStack();
        stack.translate(3.375, -10.625, 0.125);
        stack.mulPose(Axis.XP.rotationDegrees(109.375F));
        stack.mulPose(Axis.YP.rotationDegrees(-32.97F));
        stack.scale(1F, 1.3F, 0.89F);
        var expected = stack.last().normal().transform(new Vector3f(0, 1, 0));
        var output = new RecordingVertices() {
            @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
            @Override public VertexConsumer uv2(int u, int v) { return this; }
            @Override public VertexConsumer normal(float x, float y, float z) {
                assertEquals(expected.x, x);
                assertEquals(expected.y, y);
                assertEquals(expected.z, z);
                return this;
            }
        };
        var style = TrailRenderStyle.builder(TEXTURE, (u, t, id) -> new float[]{1, 0, 0})
                .renderTypeProvider((s, texture) -> null).build();
        var path = List.of(Vec3.ZERO, new Vec3(31, -17, 528), new Vec3(31, -17, 531));
        TrailRenderApi.renderTrail(path, stack, ignored -> output, style, 0, 0);
        assertEquals(40, output.vertices.size());
        // First plane runs along X. Its first bottom vertex is one taper width below the start.
        var first = output.vertices.get(0);
        float width = TrailHelp.calculateTrailWidth(0, 0.05F, style.width());
        var point = stack.last().pose().transform(new Vector4f(-width, 0, -3, 1));
        assertEquals(point.x, first.x());
        assertEquals(point.y, first.y());
        assertEquals(point.z, first.z());
        assertEquals(output.vertices.get(1), output.vertices.get(4));
        assertEquals(output.vertices.get(2), output.vertices.get(7));
    }

    @Test
    void crossedAxesMatchArbitraryPlaneApiAtVerticalTurnsAndRepeatedPoints() {
        var path = List.of(Vec3.ZERO, Vec3.ZERO, new Vec3(0, 4, 0), new Vec3(0, 17, 0), Vec3.ZERO,
                new Vec3(-0.3, 7, 4), new Vec3(0.09, -6, 0.01), new Vec3(1, 0, 3));
        var expected = TrailHelp.calculatePerpendicularSets(TrailHelp.calculateSmoothDirections(path), 2);
        var actual = TrailHelp.crossedAxes(path);
        assertEquals(2, actual.length);
        for (int plane = 0; plane < 2; plane++) {
            assertEquals(path.size(), actual[plane].length);
            for (int i = 0; i < path.size(); i++) {
                assertEquals(expected.get(i)[plane], actual[plane][i]);
            }
        }
        assertTrue(TrailHelp.calculateSmoothDirections(List.of(Vec3.ZERO)).isEmpty());
    }

    @Test
    void smoothDirectionsUseTheOriginalThresholdAndDoNotAliasScratchVectors() {
        var zero = Vec3.ZERO;
        var forward = new Vec3(1, 0, 0);
        assertEquals(List.of(zero, zero), TrailHelp.calculateSmoothDirections(List.of(zero, new Vec3(0.00009, 0, 0))));
        assertEquals(List.of(forward, forward), TrailHelp.calculateSmoothDirections(List.of(zero, new Vec3(0.0001, 0, 0))));
        var corner = List.of(zero, forward, new Vec3(1, 1, 0), forward);
        var expected = List.of(forward, new Vec3(1, 1, 0).normalize(), new Vec3(0, 1, 0), new Vec3(0, -1, 0));
        assertEquals(expected, TrailHelp.calculateSmoothDirections(corner));
        var axes = TrailHelp.calculatePerpendicularSets(List.of(forward, new Vec3(0, 1, 0)), 4);
        assertEquals(new Vec3(0, 0, -1), axes.get(0)[0]);
        assertEquals(new Vec3(0, 0, 1), axes.get(1)[0]);
        assertEquals(1, axes.get(0)[2].y, 1.0E-12);
    }

    @Test
    void oldColorCallbacksAndNewOutputBuffersHaveIdenticalChannels() {
        var palette = List.of(0xFF0000, 0x00FF00, 0x0000FF);
        var old = TrailRenderStyle.builder(TEXTURE, (u, t, id) -> TrailHelp.interpolateGradientColor(u, palette)).build();
        var writer = TrailRenderStyle.builder(TEXTURE, (u, t, id, rgb) -> TrailHelp.interpolateGradientColor(u, palette, rgb)).build();
        var rgb = new float[3];
        for (int i = 0; i <= 100; i++) {
            writer.writeColor(i / 100F, 2F, 7, rgb);
            assertArrayEquals(old.color(i / 100F, 2F, 7), rgb);
        }
        assertArrayEquals(new float[]{0.5F, 0.5F, 0.0F}, writer.color(0.25F, 1F, 2));
        assertArrayEquals(new float[]{1, 1, 1}, TrailHelp.interpolateGradientColor(0.4F, List.of()));
        assertArrayEquals(new float[]{0, 1, 0}, TrailHelp.interpolateGradientColor(0.6F, List.of(0x00FF00)));
    }
}
