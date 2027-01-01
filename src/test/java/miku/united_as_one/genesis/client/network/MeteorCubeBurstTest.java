package miku.united_as_one.genesis.client.network;

import miku.united_as_one.genesis.network.packet.MeteorGlowCubePacket;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MeteorCubeBurstTest {
    private record Cube(double x, double y, double z, float r, float g, float b) {}

    @Test
    void seedPreservesColorDrawAndCoordinateOrder() {
        int[] palette = {0xFF1E1E, 0xFF8C00, 0xFFE600, 0x20FF40, 0x00E5FF, 0x245CFF, 0xB020FF, 0xFF22C8};
        for (long seed : new long[]{0, 1487, -1, Long.MIN_VALUE, Long.MAX_VALUE}) {
            for (int count : new int[]{0, 1, 28}) {
                var packet = new MeteorGlowCubePacket(19.75, -2.5, 116.125, count, seed);
                var actual = new ArrayList<Cube>();
                MeteorCubeBurst.emit(packet, (x, y, z, r, g, b) -> actual.add(new Cube(x, y, z, r, g, b)));
                assertEquals(count, actual.size());
                Random random = new Random(seed);
                for (int i = 0; i < count; i++) {
                    int color = palette[random.nextInt(8)];
                    assertEquals(new Cube(19.75 + (random.nextDouble() - 0.5) * 0.65,
                            -2.5 + random.nextDouble() * 0.5, 116.125 + (random.nextDouble() - 0.5) * 0.65,
                            (color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F),
                            actual.get(i));
                }
            }
        }
    }
}
