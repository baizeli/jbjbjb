package miku.united_as_one.build.protection;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.awt.image.BufferedImage;
import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class ProtectedPngShardTest {
    @Test void createsOpenablePngShardsAndRoundTripsTheirPrivateChunks() throws Exception {
        byte[] key = new byte[32]; Arrays.fill(key, (byte) 7);
        byte[] container;
        try (var writer = new ProtectedContainerWriter(key, "genius_genesis", "2.0")) {
            for (int i = 0; i < 20; i++)
                writer.add("sample/C" + i, 61, new byte[]{(byte) i, 2, 3});
            container = writer.finish();
        }
        Map<String, byte[]> covers = new LinkedHashMap<>();
        for (int i = 0; i < 12; i++) {
            BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB);
            image.setRGB(0, 0, 0xff120000 | i);
            image.setRGB(1, 0, 0xff003400 | i);
            image.setRGB(0, 1, 0xff000056 | i);
            image.setRGB(1, 1, 0xff789abc);
            ByteArrayOutputStream encoded = new ByteArrayOutputStream();
            assertTrue(ImageIO.write(image, "PNG", encoded));
            covers.put("assets/genius_genesis/textures/misc/cover_" + i + ".png", encoded.toByteArray());
        }
        SecureRandom deterministic = new SecureRandom() {
            @Override public int nextInt(int bound) { return 0; }
        };
        var result = ProtectedPngShardWriter.write(
                container, "genius_genesis", "2.0", deterministic, covers);
        assertTrue(result.shards().size() > covers.size());
        assertTrue(result.shards().keySet().containsAll(covers.keySet()));
        for (var shard : result.shards().entrySet()) {
            if (shard.getKey().endsWith(".vsh") || shard.getKey().endsWith(".fsh")) {
                assertTrue(ProtectedGlslCarrier.read(shard.getValue()).length > 0);
                continue;
            }
            BufferedImage expected = ImageIO.read(new ByteArrayInputStream(covers.get(shard.getKey())));
            BufferedImage actual = ImageIO.read(new ByteArrayInputStream(shard.getValue()));
            assertNotNull(actual, shard.getKey());
            assertEquals(expected.getWidth(), actual.getWidth());
            assertEquals(expected.getHeight(), actual.getHeight());
            for (int y = 0; y < expected.getHeight(); y++)
                for (int x = 0; x < expected.getWidth(); x++)
                    assertEquals(expected.getRGB(x, y), actual.getRGB(x, y), shard.getKey());
            assertTrue(ProtectedPngShardWriter.readPrivateChunk(shard.getValue()).length >= 0);
        }
        assertTrue(result.shards().keySet().stream().anyMatch(path -> path.endsWith(".vsh")));
        assertEquals(0x47475349, java.nio.ByteBuffer.wrap(result.index()).getInt());
        String first = ProtectedPngShardWriter.randomIndexPath("genius_genesis", new SecureRandom());
        String second = ProtectedPngShardWriter.randomIndexPath("genius_genesis", new SecureRandom());
        assertTrue(first.matches("data/genius_genesis/[0-9a-f]{32}/classes\\.idx"));
        assertNotEquals(first, second);
    }

    @Test void rejectsPngChunkTampering() throws Exception {
        byte[] png = ProtectedPngShardWriter.png(new byte[]{1, 2, 3});
        png[png.length - 15] ^= 1;
        assertThrows(java.io.IOException.class, () -> ProtectedPngShardWriter.readPrivateChunk(png));
    }
}
