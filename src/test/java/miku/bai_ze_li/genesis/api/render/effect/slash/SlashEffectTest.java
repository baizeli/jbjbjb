package miku.bai_ze_li.genesis.api.render.effect.slash;

import miku.bai_ze_li.genesis.api.render.RecordingVertices;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SlashEffectTest {
    @Test
    void ribbonHasTwentySegmentsAndConsistentSeams() {
        var buffer = new RecordingVertices();
        SlashEffect.drawRibbon(buffer, new Matrix4f(), 0.5F, 1, 0.25F);
        var vertices = buffer.vertices;
        assertEquals(120, vertices.size());
        for (int i = 0; i < 20; i++) {
            int p = i * 6;
            assertEquals(vertices.get(p), vertices.get(p + 3));
            assertEquals(vertices.get(p + 2), vertices.get(p + 4));
            assertEquals(i / 20F, vertices.get(p).u());
            assertEquals((i + 1) / 20F, vertices.get(p + 2).u());
            assertEquals(0F, vertices.get(p).v());
            assertEquals(1F, vertices.get(p + 5).v());
            if (i > 0) {
                assertEquals(vertices.get(p - 5), vertices.get(p));
                assertEquals(vertices.get(p - 4), vertices.get(p + 5));
            }
        }
        for (var vertex : vertices) {
            assertTrue(Double.isFinite(vertex.x()) && Double.isFinite(vertex.y()));
            assertEquals(0x7FFFFF3F, vertex.rgba());
        }
    }

    @Test
    void packedCleaveProgressNeverWrapsDuringTheFade() {
        var buffer = new RecordingVertices();
        var matrix = new Matrix4f();
        int previous = 0;
        for (int subTick = 0; subTick < 18 * 8; subTick++) {
            float age = subTick / 8.0F;
            buffer.vertices.clear();
            SlashEffect.drawRibbon(buffer, matrix, SlashEffect.cleaveChannel(age), 1, 1);
            int channel = buffer.vertices.get(0).rgba() >>> 24;
            assertTrue(channel >= previous, "Cleave moved backwards at " + age);
            if (age >= 7) assertEquals(255, channel);
            previous = channel;
        }
    }

    @Test
    void lifetimeAndUniformBoundaries() {
        var red = new SlashEffect(Vec3.ZERO, 0, 0, 0xFFBF0D0D);
        var secondRed = new SlashEffect(Vec3.ZERO, 45, 10, 0xFFBF0D0D);
        var blue = new SlashEffect(Vec3.ZERO, 0, 0, 0xFFAEEBFF);
        assertTrue(red.sharesUniforms(secondRed, false));
        assertTrue(red.sharesUniforms(secondRed, true));
        assertFalse(red.sharesUniforms(blue, false));
        assertFalse(red.sharesUniforms(blue, true));
        SlashEffectManager.clear();
        try {
            SlashEffectManager.add(red);
            for (int i = 0; i < 18; i++) {
                assertFalse(red.isFinished());
                assertFalse(SlashEffectManager.isEmpty());
                SlashEffectManager.tick();
                assertTrue(red.sharesUniforms(secondRed, false));
                assertFalse(red.sharesUniforms(secondRed, true));
            }
            assertTrue(red.isFinished());
            assertTrue(SlashEffectManager.isEmpty());
        } finally {
            SlashEffectManager.clear();
        }
    }
}
