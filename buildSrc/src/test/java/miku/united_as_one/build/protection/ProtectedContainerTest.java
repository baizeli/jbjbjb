package miku.united_as_one.build.protection;

import org.junit.jupiter.api.Test;

import javax.crypto.AEADBadTagException;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProtectedContainerTest {
    private static final String MOD_ID = "genius_genesis";
    private static final String MOD_VERSION = "1.20.1-forge-2.0";

    @Test
    void roundTripsTwoIndependentlyEncryptedClasses() throws Exception {
        byte[] key = testKey();
        byte[] encoded;
        try (ProtectedContainerWriter writer = new ProtectedContainerWriter(
                key, MOD_ID, MOD_VERSION, new SecureRandom(new byte[]{1, 2, 3}))) {
            writer.add("sample/A", 61, new byte[]{1, 2, 3});
            writer.add("sample/B", 61, new byte[]{4, 5});
            encoded = writer.finish();
        }
        ProtectedContainer container = ProtectedContainerReader.read(encoded, MOD_ID, MOD_VERSION);
        assertEquals(2, container.names().size());
        assertArrayEquals(new byte[]{1, 2, 3}, container.decrypt("sample/A", key));
        assertArrayEquals(new byte[]{4, 5}, container.decrypt("sample/B", key));
        org.junit.jupiter.api.Assertions.assertFalse(Arrays.equals(
                container.record("sample/A").nonce(), container.record("sample/B").nonce()));
    }

    @Test
    void rejectsModifiedCiphertextAndWrongMetadata() throws Exception {
        byte[] key = testKey();
        byte[] encoded = oneRecord(key);
        encoded[encoded.length - 1] ^= 1;
        ProtectedContainer tampered = ProtectedContainerReader.read(encoded, MOD_ID, MOD_VERSION);
        assertThrows(AEADBadTagException.class, () -> tampered.decrypt("sample/A", key));

        assertThrows(IOException.class,
                () -> ProtectedContainerReader.read(oneRecord(key), MOD_ID, "wrong-version"));
    }

    @Test
    void rejectsDuplicateNamesTruncationAndTrailingData() throws Exception {
        byte[] key = testKey();
        try (ProtectedContainerWriter writer = new ProtectedContainerWriter(key, MOD_ID, MOD_VERSION)) {
            writer.add("sample/A", 61, new byte[]{1});
            assertThrows(IllegalArgumentException.class,
                    () -> writer.add("sample/A", 61, new byte[]{2}));
        }

        byte[] encoded = oneRecord(key);
        assertThrows(IOException.class, () -> ProtectedContainerReader.read(
                Arrays.copyOf(encoded, encoded.length - 1), MOD_ID, MOD_VERSION));
        byte[] trailing = Arrays.copyOf(encoded, encoded.length + 1);
        assertThrows(IOException.class, () -> ProtectedContainerReader.read(trailing, MOD_ID, MOD_VERSION));
    }

    @Test
    void rejectsDottedNamesAndNonJava17Classes() {
        byte[] key = testKey();
        try (ProtectedContainerWriter writer = new ProtectedContainerWriter(key, MOD_ID, MOD_VERSION)) {
            assertThrows(IllegalArgumentException.class,
                    () -> writer.add("sample.A", 61, new byte[]{1}));
            assertThrows(IllegalArgumentException.class,
                    () -> writer.add("sample/A", 65, new byte[]{1}));
        }
    }

    private static byte[] oneRecord(byte[] key) {
        try (ProtectedContainerWriter writer = new ProtectedContainerWriter(key, MOD_ID, MOD_VERSION)) {
            writer.add("sample/A", 61, new byte[]{1, 2, 3});
            return writer.finish();
        }
    }

    private static byte[] testKey() {
        byte[] key = new byte[32];
        Arrays.fill(key, (byte) 7);
        return key;
    }
}
