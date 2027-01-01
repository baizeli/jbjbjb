package miku.united_as_one.genesis.client.render.cosmic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class CosmicAtlasTest {
    @Test
    void restitchReplacesAllTenSlotsInBothLayouts() {
        float[] items = new float[40];
        float[] trails = new float[40];
        for (int reload = 0; reload < 3; reload++) {
            float[] expectedItems = new float[40];
            float[] expectedTrails = new float[40];
            for (int i = 0; i < 10; i++) {
                float base = (reload * 10 + i) / 32F;
                float u0 = base, v0 = base + 0.001F, u1 = base + 0.002F, v1 = base + 0.003F;
                CosmicAtlas.writeUvs(items, trails, i * 4, u0, v0, u1, v1);
                System.arraycopy(new float[]{u0, v0, u1, v1}, 0, expectedItems, i * 4, 4);
                System.arraycopy(new float[]{u0, u1, v0, v1}, 0, expectedTrails, i * 4, 4);
            }
            assertArrayEquals(expectedItems, items);
            assertArrayEquals(expectedTrails, trails);
        }
    }
}
