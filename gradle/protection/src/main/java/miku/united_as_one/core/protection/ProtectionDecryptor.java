package miku.united_as_one.core.protection;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Objects;

public final class ProtectionDecryptor {
    private final String modId;
    private final String modVersion;
    private final String buildId;
    private final byte[] containerId;
    public ProtectionDecryptor(String modId, String modVersion, String buildId, byte[] containerId) {
        this.modId = Objects.requireNonNull(modId);
        this.modVersion = Objects.requireNonNull(modVersion);
        ProtectionProtocol.buildIdBytes(buildId);
        if (containerId == null || containerId.length != ProtectionProtocol.CONTAINER_ID_SIZE)
            throw new IllegalArgumentException("invalid containerId");
        this.buildId = buildId;
        this.containerId = containerId.clone();
    }
    public byte[] decryptClass(String name, int entryIndex, byte[] classId, byte[] classSalt,
                               int plainSize, byte[] metadataHash, byte[] record) {
        byte[] expectedHash = ProtectionProtocol.metadataHash(modId, modVersion, name);
        if (!java.security.MessageDigest.isEqual(expectedHash, metadataHash))
            throw new ProtectionException("protected class metadata mismatch");
        byte[] aad = ProtectionProtocol.classAad(ProtectionProtocol.CLASS_VERSION, buildId, containerId,
                classId, classSalt, entryIndex, plainSize, record.length - 16, expectedHash);
        byte[] result = decryptAuthenticated(aad, record);
        if (result.length != plainSize || result.length < 8 || ByteBuffer.wrap(result).getInt() != 0xCAFEBABE) {
            Arrays.fill(result, (byte) 0);
            throw new ProtectionException("invalid decrypted class: " + name);
        }
        return result;
    }
    public static byte[] decryptAuthenticated(byte[] aad, byte[] record) {
        if (record == null || record.length < 32 || record.length > ProtectionProtocol.MAX_CLASS_CIPHERTEXT_SIZE + 16
                || ByteBuffer.wrap(record, 12, 4).getInt() != record.length - 16)
            throw new ProtectionException("invalid protected record length");
        byte[] payload = record.clone();
        try {
            byte[] result = NativeClassDecryptor.decrypt(aad, payload);
            if (result == null) throw new ProtectionException("Native returned no authenticated plaintext");
            return result;
        } finally {
            Arrays.fill(payload, (byte) 0);
        }
    }
}
