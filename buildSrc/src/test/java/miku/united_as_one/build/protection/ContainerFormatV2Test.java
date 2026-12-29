package miku.united_as_one.build.protection;

import org.junit.jupiter.api.Test;

import java.security.SecureRandom;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class ContainerFormatV2Test {
    private static final String BUILD_ID = "00112233445566778899aabbccddeeff";
    private static final byte[] CONTAINER_ID = java.util.HexFormat.of()
            .parseHex("ffeeddccbbaa99887766554433221100");

    @Test
    void roundTripBindsVersionBuildAndContainerIdentity() throws Exception {
        assertEquals(2, ContainerFormat.VERSION);
        byte[] key = new byte[32];
        Arrays.fill(key, (byte) 0x5a);
        byte[] encoded;
        try (var writer = new ProtectedContainerWriter(key, "genius_genesis", "2.0",
                BUILD_ID, CONTAINER_ID, new SecureRandom(new byte[]{4, 2}))) {
            writer.add("sample/Secret", 61, new byte[]{1, 2, 3});
            encoded = writer.finish();
        }

        ProtectedContainer parsed = ProtectedContainerReader.read(
                encoded, "genius_genesis", "2.0", BUILD_ID);
        assertEquals(BUILD_ID, parsed.buildId());
        assertArrayEquals(CONTAINER_ID, parsed.containerId());
        assertArrayEquals(new byte[]{1, 2, 3}, parsed.decrypt("sample/Secret", key));
        assertThrows(java.io.IOException.class, () -> ProtectedContainerReader.read(
                encoded, "genius_genesis", "2.0", "ffffffffffffffffffffffffffffffff"));
    }

    @Test
    void rejectsInvalidBuildAndContainerIdentifiers() {
        byte[] key = new byte[32];
        assertThrows(IllegalArgumentException.class, () -> new ProtectedContainerWriter(
                key, "genius_genesis", "2.0", "not-a-build", CONTAINER_ID, new SecureRandom()));
        assertThrows(IllegalArgumentException.class, () -> new ProtectedContainerWriter(
                key, "genius_genesis", "2.0", BUILD_ID, new byte[15], new SecureRandom()));
    }
}
