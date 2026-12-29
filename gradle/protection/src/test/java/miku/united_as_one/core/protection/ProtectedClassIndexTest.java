package miku.united_as_one.core.protection;

import org.junit.jupiter.api.Test;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import static org.junit.jupiter.api.Assertions.*;

class ProtectedClassIndexTest {
    private static final String PATH = "assets/genius_genesis/textures/misc/cosmic_0.png";
    private record Fixture(byte[] index, byte[] png) {}

    private Fixture fixture(int count) throws IOException {
        var indexBytes = new ByteArrayOutputStream(); var out = new DataOutputStream(indexBytes);
        var shard = new ByteArrayOutputStream();
        out.writeInt(0x47475349); out.writeShort(2); out.writeShort(1);
        out.write(HexFormat.of().parseHex("00112233445566778899aabbccddeeff"));
        out.write(HexFormat.of().parseHex("ffeeddccbbaa99887766554433221100"));
        out.writeInt(count);
        for (int i = 0; i < count; i++) {
            byte[] name = ("sample/C" + i).getBytes(java.nio.charset.StandardCharsets.UTF_8);
            out.writeShort(name.length); out.write(name); out.writeShort(61);
            byte[] classId = new byte[16]; classId[0] = (byte) i; out.write(classId);
            byte[] classSalt = new byte[32]; classSalt[0] = (byte) (i + 1); out.write(classSalt);
            out.writeInt(0); out.write(new byte[32]);
            byte[] path = PATH.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            out.writeByte(1); out.writeByte(0); out.writeShort(path.length); out.write(path);
            int offset = shard.size();
            byte[] nonce = new byte[12]; nonce[0] = (byte) i;
            shard.write(nonce); new DataOutputStream(shard).writeInt(16); shard.write(new byte[16]);
            out.writeInt(offset); out.writeInt(32);
        }
        return new Fixture(indexBytes.toByteArray(), png(shard.toByteArray()));
    }

    private ProtectedClassIndex load(Fixture fixture) throws IOException {
        return ProtectedClassIndex.load(new ByteArrayInputStream(fixture.index()),
                path -> new ByteArrayInputStream(fixture.png()));
    }

    @Test void returnsIndependentPayloadCopiesAndDistinctNameForms() throws Exception {
        var index = load(fixture(2));
        assertEquals(Set.of("sample/C0", "sample/C1"), index.internalNames());
        assertEquals(Set.of("sample.C0", "sample.C1"), index.dottedNames());
        assertEquals("00112233445566778899aabbccddeeff", index.buildId());
        assertArrayEquals(HexFormat.of().parseHex("ffeeddccbbaa99887766554433221100"), index.containerId());
        assertEquals(1, index.entryIndex("sample/C1"));
        assertEquals(1, index.classId("sample/C1")[0]);
        byte[] first = index.encryptedRecord("sample/C0"); first[0] = 99;
        assertEquals(0, index.encryptedRecord("sample/C0")[0]);
        assertThrows(UnsupportedOperationException.class, () -> index.internalNames().clear());
        assertThrows(ProtectionException.class, () -> index.encryptedRecord("missing/Type"));
    }

    @Test void rejectsTruncationTrailingDataOversizedCountAndTamperedShard() throws Exception {
        Fixture fixture = fixture(1); byte[] good = fixture.index();
        for (int length : new int[]{0, 4, 10, good.length - 1})
            assertThrows(IOException.class, () -> ProtectedClassIndex.load(
                    new ByteArrayInputStream(Arrays.copyOf(good, length)), path -> new ByteArrayInputStream(fixture.png())));
        assertThrows(IOException.class, () -> ProtectedClassIndex.load(
                new ByteArrayInputStream(Arrays.copyOf(good, good.length + 1)), path -> new ByteArrayInputStream(fixture.png())));
        byte[] oversized = good.clone(); java.nio.ByteBuffer.wrap(oversized).putInt(40, Integer.MAX_VALUE);
        assertThrows(IOException.class, () -> ProtectedClassIndex.load(
                new ByteArrayInputStream(oversized), path -> new ByteArrayInputStream(fixture.png())));
        byte[] tampered = fixture.png().clone(); tampered[tampered.length - 15] ^= 1;
        var index = ProtectedClassIndex.load(new ByteArrayInputStream(good), path -> new ByteArrayInputStream(tampered));
        assertThrows(ProtectionException.class, () -> index.encryptedRecord("sample/C0"));
    }

    private byte[] png(byte[] privateData) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        bytes.write(new byte[]{(byte)137,80,78,71,13,10,26,10});
        ByteArrayOutputStream header = new ByteArrayOutputStream(); DataOutputStream h = new DataOutputStream(header);
        h.writeInt(1); h.writeInt(1); h.write(new byte[]{8,6,0,0,0});
        chunk(bytes, "IHDR", header.toByteArray());
        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        try (DeflaterOutputStream z = new DeflaterOutputStream(compressed)) { z.write(new byte[5]); }
        chunk(bytes, "IDAT", compressed.toByteArray()); chunk(bytes, "ggCD", privateData); chunk(bytes, "IEND", new byte[0]);
        return bytes.toByteArray();
    }
    private void chunk(OutputStream target, String type, byte[] data) throws IOException {
        DataOutputStream out = new DataOutputStream(target); byte[] name = type.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        out.writeInt(data.length); out.write(name); out.write(data);
        CRC32 crc = new CRC32(); crc.update(name); crc.update(data); out.writeInt((int) crc.getValue());
    }
}
