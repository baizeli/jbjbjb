package miku.united_as_one.build.protection;

import org.junit.jupiter.api.Test;

import java.io.*;
import java.nio.file.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class ManualVmpSessionTest {
    @Test void signedInventoryPathsAreReadWithoutChangingOrderRequirements() throws Exception {
        byte[] buildId = HexFormat.of().parseHex("00112233445566778899aabbccddeeff");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(ProtectedManifestSigner.MAGIC);
            out.writeShort(ContainerFormat.VERSION); out.writeShort(0);
            out.write(buildId); out.writeByte(1); out.writeInt(2);
            entry(out, "lib/genesis_bootstrap.dll", 12);
            entry(out, "protection/manifest.properties", 34);
        }
        assertEquals(List.of("lib/genesis_bootstrap.dll", "protection/manifest.properties"),
                ManualVmpSession.readSignedPaths(bytes.toByteArray(), "00112233445566778899aabbccddeeff", "native-protected"));
    }

    @Test void requestRejectsReuse() throws Exception {
        Path root = Files.createTempDirectory("manual-vmp-test");
        try {
            Properties request = new Properties();
            request.setProperty("buildId", "00112233445566778899aabbccddeeff");
            request.setProperty("edition", "pure-java-protected");
            request.setProperty("base.sha256", "0".repeat(64));
            ManualVmpSession.writeRequest(root, request);
            assertEquals("pure-java-protected", ManualVmpSession.readRequest(root).getProperty("edition"));
            assertThrows(IOException.class, () -> ManualVmpSession.writeRequest(root, request));
        } finally {
            Files.walk(root).sorted(Comparator.reverseOrder()).forEach(path -> { try { Files.deleteIfExists(path); } catch (IOException ignored) {} });
        }
    }

    private static void entry(DataOutputStream out, String path, long size) throws IOException {
        byte[] name = path.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        out.writeShort(name.length); out.write(name); out.writeLong(size); out.write(new byte[32]);
    }
}
