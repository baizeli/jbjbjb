package miku.bai_ze_li.genesis.api.render.shader;

import org.joml.Vector4f;

/** Safe to retain across deferred render passes even if the caller reuses its input vector. */
public record GenesisItemShaderEffect(int useType, float scale, float red, float green, float blue, float alpha) {
    public GenesisItemShaderEffect(int useType, float scale, Vector4f color) {
        this(useType, scale, color.x, color.y, color.z, color.w);
    }

    public Vector4f color() {
        return new Vector4f(red, green, blue, alpha);
    }

    public Vector4f copyColor() {
        return color();
    }
}
