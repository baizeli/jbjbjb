package miku.united_as_one.genesis.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import miku.bai_ze_li.genesis.api.render.cosmic.AvaritiaShaders;
import miku.united_as_one.genesis.Genesis;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** Access protected render state through RenderType and construct each batch key only once. */
public final class GenesisRenderTypes extends RenderType {
    public static final ResourceLocation DEATH_LASER_TEXTURE = Genesis.id("textures/entity/laser/death_beam.png");
    public static final RenderType DEATH_BEAM = create("glow_beam",
            DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256,
            true, true, CompositeState.builder()
                    .setTextureState(new TextureStateShard(DEATH_LASER_TEXTURE, false, false))
                    .setShaderState(RENDERTYPE_EYES_SHADER)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setOverlayState(OVERLAY)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));

    public static final RenderType COSMIC_BACKGROUND = create(
            "genesis_cosmic_tooltip_background",
            DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
            VertexFormat.Mode.QUADS,
            256, false, false,
            CompositeState.builder()
                    .setShaderState(new ShaderStateShard(() -> AvaritiaShaders.cosmicShader))
                    .setTextureState(AvaritiaShaders.RenderStateShardAccess.COSMIC_TEXTURE_ISOLATED)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setLightmapState(LIGHTMAP)
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .createCompositeState(true));

    private GenesisRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize,
                               boolean crumbling, boolean sorted, Runnable setup, Runnable clear) {
        super(name, format, mode, bufferSize, crumbling, sorted, setup, clear);
    }
}
