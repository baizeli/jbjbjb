package miku.bai_ze_li.genesis.api.render;

import miku.bai_ze_li.genesis.api.render.outline.GenesisEffect;
import miku.bai_ze_li.genesis.api.render.shader.GenesisItemShaderEffect;
import miku.bai_ze_li.genesis.api.render.tooltip.TooltipParticleSystem;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RenderConfigurationTest {
    @Test
    void deferredPassesKeepColorsAndEffectIndices() {
        var color = new Vector4f(0.25F, 0.5F, 0.75F, 1);
        var effect = new GenesisItemShaderEffect(15, 0.6F, color);
        color.zero();
        effect.color().zero();
        assertEquals(new Vector4f(0.25F, 0.5F, 0.75F, 1), effect.copyColor());
        var effects = GenesisEffect.getCachedValues();
        effects[0] = null;
        assertSame(GenesisEffect.BLACK_RED, GenesisEffect.fromOrdinal(0));
        for (var entry : GenesisEffect.values()) {
            assertSame(entry, GenesisEffect.byId(entry.getId()));
            assertSame(entry, GenesisEffect.fromOrdinal(entry.ordinal()));
        }
        assertNull(GenesisEffect.fromOrdinal(GenesisEffect.getEffectCount()));
        assertNull(GenesisEffect.byId("missing"));
    }

    @Test
    void reusesUvCoordinatesAndWrapsPartialRows() {
        var texture = ResourceLocation.fromNamespaceAndPath("genesis_api", "textures/misc/cosmic_5.png");
        var single = new TooltipParticleSystem.ParticleTextureInfo(texture);
        assertSame(single.getFrameUV(0), single.getFrameUV(42));
        assertEquals(1, single.getFrameUV(0).u2);
        var strip = new TooltipParticleSystem.ParticleTextureInfo(texture, 7, 60, 1);
        assertEquals(6 * (1.0F / 7), strip.getFrameUV(6).v1);
        assertSame(strip.getFrameUV(6), strip.getFrameUV(-1));
        var grid = new TooltipParticleSystem.ParticleTextureInfo(texture, 5, 30, 3);
        var last = grid.getFrameUV(4);
        assertSame(last, grid.getFrameUV(9));
        assertEquals(1.0F / 3, last.u1);
        assertEquals(2.0F / 3, last.u2);
        assertEquals(0.5F, last.v1);
        assertEquals(1, last.v2);
    }
}
