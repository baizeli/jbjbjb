package miku.united_as_one.build.protection;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Objects;

/** Versioned binary and authenticated-data contract for protected classes. */
public final class ContainerFormat {
    public static final int MAGIC = 0x47474350; // GGCP
    public static final int SHARD_INDEX_MAGIC = 0x47475349; // GGSI
    public static final int VERSION = 2;
    public static final int FLAGS = 0;
    public static final int CLASS_VERSION = 61;
    public static final int NONCE_SIZE = 12;
    public static final int GCM_TAG_SIZE = 16;
    public static final int BUILD_ID_SIZE = 16;
    public static final int CONTAINER_ID_SIZE = 16;
    public static final int CLASS_ID_SIZE = 16;
    public static final int CLASS_SALT_SIZE = 32;
    public static final int METADATA_HASH_SIZE = 32;
    public static final int MAX_RECORDS = 65_535;
    public static final int MAX_CLASS_CIPHERTEXT_SIZE = 64 * 1024 * 1024;
    public static final int MAX_CONTAINER_SIZE = 512 * 1024 * 1024;

    private ContainerFormat() {
    }

    public static byte[] aad(int classVersion, String buildId, byte[] containerId, byte[] classId,
                             byte[] classSalt, int entryIndex, int plainSize, int cipherSize,
                             byte[] metadataHash) {
        validateClassVersion(classVersion);
        byte[] build = buildIdBytes(buildId);
        validateContainerId(containerId);
        requireSize("classId", classId, CLASS_ID_SIZE);
        requireSize("classSalt", classSalt, CLASS_SALT_SIZE);
        requireSize("metadataHash", metadataHash, METADATA_HASH_SIZE);
        if (entryIndex < 0 || entryIndex >= MAX_RECORDS) throw new IllegalArgumentException("invalid entry index");
        if (plainSize < 0 || plainSize > MAX_CLASS_CIPHERTEXT_SIZE - GCM_TAG_SIZE
                || cipherSize != plainSize + GCM_TAG_SIZE)
            throw new IllegalArgumentException("invalid protected class sizes");
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeInt(MAGIC);
            out.writeShort(VERSION);
            out.write(build);
            out.write(containerId);
            out.write(classId);
            out.write(classSalt);
            out.writeInt(entryIndex);
            out.writeShort(classVersion);
            out.writeInt(plainSize);
            out.writeInt(cipherSize);
            out.write(metadataHash);
            out.flush();
            return bytes.toByteArray();
        } catch (IOException impossible) {
            throw new AssertionError(impossible);
        }
    }

    public static byte[] classKeyInfo(byte[] buildId, byte[] containerId, byte[] classId, int entryIndex) {
        requireSize("buildId", buildId, BUILD_ID_SIZE);
        validateContainerId(containerId);
        requireSize("classId", classId, CLASS_ID_SIZE);
        if (entryIndex < 0 || entryIndex >= MAX_RECORDS) throw new IllegalArgumentException("invalid entry index");
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeInt(0x47474b49); // GGKI
            out.writeShort(VERSION);
            out.write(buildId); out.write(containerId); out.write(classId); out.writeInt(entryIndex);
            out.flush();
            return bytes.toByteArray();
        } catch (IOException impossible) { throw new AssertionError(impossible); }
    }

    public static byte[] metadataHash(String modId, String modVersion, String internalName) {
        validateInternalName(internalName);
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeInt(0x47474d44); // GGMD
            out.writeShort(VERSION);
            writeLengthPrefixed(out, utf8("modId", modId));
            writeLengthPrefixed(out, utf8("modVersion", modVersion));
            writeLengthPrefixed(out, utf8("internalName", internalName));
            out.flush();
            return MessageDigest.getInstance("SHA-256").digest(bytes.toByteArray());
        } catch (IOException impossible) {
            throw new AssertionError(impossible);
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
    }

    static byte[] utf8(String label, String value) {
        Objects.requireNonNull(value, label);
        if (value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be blank");
        }
        byte[] bytes;
        try {
            var buffer = StandardCharsets.UTF_8.newEncoder()
                    .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                    .encode(java.nio.CharBuffer.wrap(value));
            bytes = new byte[buffer.remaining()];
            buffer.get(bytes);
        } catch (java.nio.charset.CharacterCodingException e) {
            throw new IllegalArgumentException(label + " contains invalid Unicode", e);
        }
        if (bytes.length > 65_535) {
            throw new IllegalArgumentException(label + " is too long");
        }
        return bytes;
    }

    static void validateInternalName(String internalName) {
        utf8("internalName", internalName);
        if (internalName.indexOf('.') >= 0 || internalName.indexOf('\\') >= 0
                || internalName.indexOf(';') >= 0 || internalName.indexOf('[') >= 0 || internalName.indexOf(0) >= 0
                || internalName.startsWith("/") || internalName.endsWith("/")
                || internalName.contains("//")) {
            throw new IllegalArgumentException("class name must be a JVM internal name: " + internalName);
        }
    }

    static void validateClassVersion(int classVersion) {
        if (classVersion != CLASS_VERSION) {
            throw new IllegalArgumentException("only Java 17 class files are supported: " + classVersion);
        }
    }

    static void validateKey(byte[] key) {
        if (key == null || key.length != 32) {
            throw new IllegalArgumentException("AES-256 requires a 32-byte key");
        }
    }

    static byte[] buildIdBytes(String buildId) {
        if (buildId == null || !buildId.matches("[0-9a-f]{32}"))
            throw new IllegalArgumentException("buildId must contain 32 lowercase hexadecimal characters");
        return java.util.HexFormat.of().parseHex(buildId);
    }

    static String buildId(byte[] bytes) {
        if (bytes == null || bytes.length != BUILD_ID_SIZE) throw new IllegalArgumentException("invalid buildId bytes");
        return java.util.HexFormat.of().formatHex(bytes);
    }

    static void validateContainerId(byte[] containerId) {
        if (containerId == null || containerId.length != CONTAINER_ID_SIZE)
            throw new IllegalArgumentException("containerId must contain 16 bytes");
    }

    static void requireSize(String label, byte[] value, int size) {
        if (value == null || value.length != size)
            throw new IllegalArgumentException(label + " must contain " + size + " bytes");
    }

    private static void writeLengthPrefixed(DataOutputStream out, byte[] value) throws IOException {
        out.writeShort(value.length);
        out.write(value);
    }
}
