package miku.united_as_one.build.protection;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class ProtectedGlslCarrierTest {
    @Test void vertexAndFragmentCarriersLookLikeShadersAndRoundTrip() throws Exception {
        byte[] payload = new byte[4097];
        new SecureRandom().nextBytes(payload);
        for (ProtectedGlslCarrier.Stage stage : ProtectedGlslCarrier.Stage.values()) {
            byte[] encoded = ProtectedGlslCarrier.write(stage, payload, seeded());
            String source = new String(encoded, StandardCharsets.US_ASCII);
            assertTrue(source.startsWith("#version 150\n"));
            assertTrue(source.contains("void main()"));
            assertFalse(source.contains("class"));
            assertArrayEquals(payload, ProtectedGlslCarrier.read(encoded));
        }
    }

    @Test void rejectsChangedPayload() throws Exception {
        byte[] encoded = ProtectedGlslCarrier.write(ProtectedGlslCarrier.Stage.VERTEX,
                new byte[]{1, 2, 3}, seeded());
        int middle = encoded.length / 2;
        encoded[middle] = encoded[middle] == 'A' ? (byte) 'B' : (byte) 'A';
        assertThrows(java.io.IOException.class, () -> ProtectedGlslCarrier.read(encoded));
    }

    private static SecureRandom seeded() {
        return new SecureRandom() {
            private int value;
            @Override public void nextBytes(byte[] bytes) { Arrays.fill(bytes, (byte) ++value); }
        };
    }
}
