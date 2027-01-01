package miku.bai_ze_li.genesis.api.render.particle;

import miku.bai_ze_li.genesis.api.render.RecordingVertices;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlowCubeParticleTest {
    @Test
    void preservesAllSixFacesAndWinding() {
        var buffer = new RecordingVertices();
        GlowCubeParticle.renderCube(buffer, 2, -3, 5, 0.5F, 1, 0.5F, 0.25F, 0.75F);
        int[][] signs = {
                {-1,-1,-1}, {1,-1,-1}, {1,1,-1}, {-1,1,-1},
                {-1,-1,1}, {1,-1,1}, {1,1,1}, {-1,1,1}
        };
        int[] order = {4,5,6,7, 1,0,3,2, 5,1,2,6, 0,4,7,3, 3,7,6,2, 4,0,1,5};
        assertEquals(24, buffer.vertices.size());
        for (int i = 0; i < order.length; i++) {
            int[] d = signs[order[i]];
            assertEquals(new RecordingVertices.Vertex(2 + d[0] * 0.25, -3 + d[1] * 0.25,
                    5 + d[2] * 0.25, 0, 0, 0xFF7F3FBF), buffer.vertices.get(i));
        }
    }
}
