package miku.bai_ze_li.genesis.api.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;

/** Record the actual vertex stream without a display or a GL context. */
public final class RecordingVertices implements VertexConsumer {
    public record Vertex(double x, double y, double z, float u, float v, int rgba) {}
    public final List<Vertex> vertices = new ArrayList<>();
    private double x, y, z;
    private float u, v;
    private int rgba;

    @Override
    public VertexConsumer vertex(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
        return this;
    }

    @Override
    public VertexConsumer color(int r, int g, int b, int a) {
        rgba = r << 24 | g << 16 | b << 8 | a;
        return this;
    }

    @Override
    public VertexConsumer uv(float u, float v) {
        this.u = u;
        this.v = v;
        return this;
    }

    @Override
    public void endVertex() {
        vertices.add(new Vertex(x, y, z, u, v, rgba));
    }

    @Override public VertexConsumer overlayCoords(int u, int v) { throw new AssertionError(); }
    @Override public VertexConsumer uv2(int u, int v) { throw new AssertionError(); }
    @Override public VertexConsumer normal(float x, float y, float z) { throw new AssertionError(); }
    @Override public void defaultColor(int r, int g, int b, int a) { throw new AssertionError(); }
    @Override public void unsetDefaultColor() { throw new AssertionError(); }
}
