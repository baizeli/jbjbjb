package miku.united_as_one.genesis.client.fonts;

import net.minecraft.util.Mth;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WaveGradientTest {
    @Test
    void wavePhaseIsStableAfterLongUptime() {
        for (WaveGradient wave : WaveGradient.values()) {
            assertEquals(wave.phase(1234L, 71), wave.phase(100_000_001_234L, 71));
            assertEquals(wave.phase(0L, 0), wave.phase(10_000, 100));
        }
    }

    @Test
    void atMostTwoStripsMatchTheReferenceGradient() {
        for (WaveGradient wave : WaveGradient.values()) {
            for (int i = 0; i < 10000; i++) {
                float p = i / 10000F, edge = wave.boundary(p), end = p + wave.span();
                checkStrip(wave, p, Math.min(edge, end));
                if (edge < end) {
                    float reset = edge == 1 ? 1 : 0;
                    checkStrip(wave, edge - reset, end - reset);
                }
            }
        }
    }

    private static void checkStrip(WaveGradient wave, float left, float right) {
        int a = wave.rgb(left), b = wave.rgb(right);
        for (int i = 0; i <= 16; i++) {
            float p = Mth.lerp(i / 16F, left, right);
            int reference = wave == WaveGradient.BLOOD ? Mth.hsvToRgb(0, 1 - p, 1 - p)
                    : Mth.hsvToRgb(p == 1 ? 0 : p, 1, 1);
            for (int bit = 0; bit <= 16; bit += 8) {
                int value = Math.round(Mth.lerp(i / 16F, a >> bit & 255, b >> bit & 255));
                assertTrue(Math.abs(value - (reference >> bit & 255)) <= 1);
            }
        }
    }
}
