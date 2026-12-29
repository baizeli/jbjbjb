package miku.bai_ze_li.genesis.api.render.effect;

import java.util.Objects;
import net.minecraft.resources.ResourceLocation;

public record MeleeTrailTextures(
        ResourceLocation trail,
        ResourceLocation color,
        ResourceLocation warp,
        ResourceLocation texture0,
        ResourceLocation texture1,
        ResourceLocation texture2,
        ResourceLocation bloom
) {
    public MeleeTrailTextures {
        Objects.requireNonNull(trail, "trail");
        Objects.requireNonNull(color, "color");
        Objects.requireNonNull(warp, "warp");
        Objects.requireNonNull(texture0, "texture0");
        Objects.requireNonNull(texture1, "texture1");
        Objects.requireNonNull(texture2, "texture2");
        Objects.requireNonNull(bloom, "bloom");
    }

    public MeleeTrailTextures withTrail(ResourceLocation trail) {
        return new MeleeTrailTextures(trail, color, warp, texture0, texture1, texture2, bloom);
    }

    public MeleeTrailTextures withColor(ResourceLocation color) {
        return new MeleeTrailTextures(trail, color, warp, texture0, texture1, texture2, bloom);
    }

    public MeleeTrailTextures withWarp(ResourceLocation warp) {
        return new MeleeTrailTextures(trail, color, warp, texture0, texture1, texture2, bloom);
    }

    public MeleeTrailTextures withTexture0(ResourceLocation texture0) {
        return new MeleeTrailTextures(trail, color, warp, texture0, texture1, texture2, bloom);
    }

    public MeleeTrailTextures withTexture1(ResourceLocation texture1) {
        return new MeleeTrailTextures(trail, color, warp, texture0, texture1, texture2, bloom);
    }

    public MeleeTrailTextures withTexture2(ResourceLocation texture2) {
        return new MeleeTrailTextures(trail, color, warp, texture0, texture1, texture2, bloom);
    }

    public MeleeTrailTextures withBloom(ResourceLocation bloom) {
        return new MeleeTrailTextures(trail, color, warp, texture0, texture1, texture2, bloom);
    }
}
