package miku.united_as_one.build.protection;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProtectionBootstrapDescriptorTest {
    @Test void descriptorRoundTripsWithoutReadableFieldNames() throws Exception {
        byte[] buildId = bytes(16, 1);
        byte[] sha256 = bytes(32, 33);
        var expected = new ProtectionBootstrapDescriptor.Descriptor(4, 1, true, buildId,
                "genius_genesis", "2.0", "data/genius_genesis/a9/f1.bin",
                "data/genius_genesis/72/c4.bin", "data/genius_genesis/0e/91.bin",
                List.of(new ProtectionBootstrapDescriptor.NativeEntry(1, 1,
                        "miku/united_as_one/genesis/api/spell/eldritch/genesis_bootstrap.dll", sha256)));

        byte[] encoded = ProtectionBootstrapDescriptor.encode(expected);
        var actual = ProtectionBootstrapDescriptor.decode(encoded);

        assertEquals(expected.protocol(), actual.protocol());
        assertEquals(expected.edition(), actual.edition());
        assertEquals(expected.probe(), actual.probe());
        assertArrayEquals(expected.buildId(), actual.buildId());
        assertEquals(expected.modId(), actual.modId());
        assertEquals(expected.modVersion(), actual.modVersion());
        assertEquals(expected.classIndex(), actual.classIndex());
        assertEquals(expected.inventory(), actual.inventory());
        assertEquals(expected.signature(), actual.signature());
        assertEquals(expected.natives().get(0).platform(), actual.natives().get(0).platform());
        assertEquals(expected.natives().get(0).kind(), actual.natives().get(0).kind());
        assertEquals(expected.natives().get(0).path(), actual.natives().get(0).path());
        assertArrayEquals(expected.natives().get(0).sha256(), actual.natives().get(0).sha256());
        String visible = new String(encoded, StandardCharsets.ISO_8859_1);
        assertFalse(visible.contains("manifest"));
        assertFalse(visible.contains("classIndex"));
        assertThrows(java.io.IOException.class,
                () -> ProtectionBootstrapDescriptor.decode(Arrays.copyOf(encoded, encoded.length + 1)));
    }

    @Test void randomizedMetadataPathsAreDistinctAndNonDescriptive() {
        var layout = RandomResourceLayout.create("genius_genesis", new java.security.SecureRandom());
        assertEquals(3, java.util.Set.of(layout.classIndex(), layout.inventory(), layout.signature()).size());
        for (String path : List.of(layout.classIndex(), layout.inventory(), layout.signature())) {
            assertTrue(path.matches("data/genius_genesis/[0-9a-f]{32}/[0-9a-f]{24}\\.bin"), path);
            assertFalse(path.matches("(?i).*(class|index|manifest|signature|protection).*"), path);
        }
    }

    @Test void privatePngRecordsRoundTripWithoutChangingVisiblePixels() throws Exception {
        BufferedImage image = new BufferedImage(3, 2, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, 0xff123456);
        image.setRGB(1, 0, 0x80123456);
        image.setRGB(2, 1, 0xffabcdef);
        ByteArrayOutputStream source = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(image, "PNG", source));
        var records = new LinkedHashMap<Integer, byte[]>();
        records.put(ProtectedPngChunks.BOOTSTRAP, new byte[]{1, 2, 3});
        records.put(ProtectedPngChunks.CLASS_DATA, new byte[]{4, 5});
        records.put(ProtectedPngChunks.TEXTURE_DATA, new byte[]{6, 7, 8, 9});

        byte[] carrier = ProtectedPngChunks.replace(source.toByteArray(), records);
        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(carrier));
        assertNotNull(decoded);
        for (int y = 0; y < image.getHeight(); y++)
            for (int x = 0; x < image.getWidth(); x++)
                assertEquals(image.getRGB(x, y), decoded.getRGB(x, y));
        var restored = ProtectedPngChunks.read(carrier);
        records.forEach((kind, value) -> assertArrayEquals(value, restored.get(kind)));
        assertThrows(java.io.IOException.class, () -> ProtectedPngChunks.replace(carrier, records));
        assertThrows(java.io.IOException.class,
                () -> ProtectedPngChunks.read(Arrays.copyOf(carrier, carrier.length + 1)));
    }

    private static byte[] bytes(int length, int start) {
        byte[] value = new byte[length];
        for (int i = 0; i < length; i++) value[i] = (byte) (start + i);
        return value;
    }
}
