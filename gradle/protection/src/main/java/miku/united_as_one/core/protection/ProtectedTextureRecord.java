package miku.united_as_one.core.protection;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.*;
import java.util.Arrays;

/** Strict parser for a texture ciphertext record carried inside a standard PNG. */
public final class ProtectedTextureRecord {
    private ProtectedTextureRecord() {}

    /** Keeps the service-layer copy available after Forge creates the game module layer. */
    static void ensureLinked() {}

    public static String path(byte[] record) throws IOException {
        try (DataInputStream input = header(record)) {
            int size = input.readUnsignedShort();
            if (size < 1) throw new IOException("empty texture path");
            byte[] encodedPath = input.readNBytes(size);
            if (encodedPath.length != size) throw new EOFException("truncated texture path");
            try {
                return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                        .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(encodedPath)).toString();
            } catch (CharacterCodingException e) { throw new IOException("malformed texture path", e); }
        }
    }

    public static byte[] decrypt(byte[] record, String expectedPath) throws IOException {
        try (DataInputStream input = header(record)) {
            int size = input.readUnsignedShort();
            if (size < 1) throw new IOException("empty texture path");
            byte[] encodedPath = input.readNBytes(size);
            if (encodedPath.length != size) throw new EOFException("truncated texture path");
            String path;
            try {
                path = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                        .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(encodedPath)).toString();
            } catch (CharacterCodingException e) { throw new IOException("malformed texture path", e); }
            if (!path.equals(expectedPath)) throw new ProtectionException("texture resource mismatch");
            byte[] payload = input.readAllBytes();
            try {
                return ProtectionDecryptor.decryptAuthenticated(
                        ("genius_genesis.texture.v2\0" + path).getBytes(StandardCharsets.UTF_8), payload);
            } finally { Arrays.fill(payload, (byte) 0); }
        }
    }

    private static DataInputStream header(byte[] record) throws IOException {
        if (record == null || record.length > ProtectionProtocol.MAX_CLASS_CIPHERTEXT_SIZE)
            throw new IOException("oversized texture record");
        DataInputStream input = new DataInputStream(new ByteArrayInputStream(record));
        if (input.readInt() != 0x47475458 || input.readUnsignedShort() != 2 || input.readUnsignedShort() != 0) {
            input.close();
            throw new IOException("invalid texture record header");
        }
        return input;
    }
}
