package miku.united_as_one.build.protection;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Strict, bounded parser for the protected class container. */
public final class ProtectedContainerReader {
    private ProtectedContainerReader() {
    }

    public static ProtectedContainer read(byte[] container, String modId, String modVersion) throws IOException {
        return read(container, modId, modVersion, null);
    }

    public static ProtectedContainer read(byte[] container, String modId, String modVersion,
                                          String expectedBuildId) throws IOException {
        Objects.requireNonNull(container, "container");
        ContainerFormat.utf8("modId", modId);
        ContainerFormat.utf8("modVersion", modVersion);
        if (container.length < 44 || container.length > ContainerFormat.MAX_CONTAINER_SIZE) {
            throw new IOException("invalid protected class container size");
        }

        DataInputStream in = new DataInputStream(new ByteArrayInputStream(container));
        if (in.readInt() != ContainerFormat.MAGIC) {
            throw new IOException("invalid protected class container magic");
        }
        if (in.readUnsignedShort() != ContainerFormat.VERSION) {
            throw new IOException("unsupported protected class container version");
        }
        if (in.readUnsignedShort() != ContainerFormat.FLAGS) {
            throw new IOException("unsupported protected class container flags");
        }
        String buildId = ContainerFormat.buildId(readExact(in, ContainerFormat.BUILD_ID_SIZE, "build identifier"));
        if (expectedBuildId != null && !buildId.equals(expectedBuildId))
            throw new IOException("protected container build identifier mismatch");
        byte[] containerId = readExact(in, ContainerFormat.CONTAINER_ID_SIZE, "container identifier");
        int count = in.readInt();
        if (count < 0 || count > ContainerFormat.MAX_RECORDS) {
            throw new IOException("invalid protected class count");
        }

        Map<String, ProtectedRecord> records = new LinkedHashMap<>();
        Set<String> nonces = new HashSet<>();
        Set<String> classIds = new HashSet<>();
        for (int index = 0; index < count; index++) {
            int nameLength = readUnsignedShort(in, "class name length");
            if (nameLength == 0) {
                throw new IOException("empty protected class name");
            }
            String internalName = decodeUtf8(readExact(in, nameLength, "class name"));
            try {
                ContainerFormat.validateInternalName(internalName);
            } catch (IllegalArgumentException e) {
                throw new IOException("invalid protected class name", e);
            }
            int classVersion = readUnsignedShort(in, "class version");
            if (classVersion != ContainerFormat.CLASS_VERSION) {
                throw new IOException("unsupported protected class version: " + classVersion);
            }
            byte[] classId = readExact(in, ContainerFormat.CLASS_ID_SIZE, "class identifier");
            if (!classIds.add(Base64.getEncoder().encodeToString(classId)))
                throw new IOException("duplicate protected class identifier");
            byte[] classSalt = readExact(in, ContainerFormat.CLASS_SALT_SIZE, "class salt");
            int plainSize = in.readInt();
            if (plainSize < 0 || plainSize > ContainerFormat.MAX_CLASS_CIPHERTEXT_SIZE - ContainerFormat.GCM_TAG_SIZE)
                throw new IOException("invalid protected class plaintext length");
            byte[] metadataHash = readExact(in, ContainerFormat.METADATA_HASH_SIZE, "metadata hash");
            if (!java.security.MessageDigest.isEqual(metadataHash,
                    ContainerFormat.metadataHash(modId, modVersion, internalName)))
                throw new IOException("protected class metadata hash mismatch");
            byte[] nonce = readExact(in, ContainerFormat.NONCE_SIZE, "nonce");
            if (!nonces.add(Base64.getEncoder().encodeToString(nonce))) {
                throw new IOException("duplicate AES-GCM nonce");
            }
            int ciphertextLength;
            try {
                ciphertextLength = in.readInt();
            } catch (EOFException e) {
                throw new EOFException("truncated ciphertext length");
            }
            if (ciphertextLength < ContainerFormat.GCM_TAG_SIZE
                    || ciphertextLength > ContainerFormat.MAX_CLASS_CIPHERTEXT_SIZE
                    || ciphertextLength != plainSize + ContainerFormat.GCM_TAG_SIZE) {
                throw new IOException("invalid protected class ciphertext length");
            }
            byte[] ciphertext = readExact(in, ciphertextLength, "ciphertext");
            ProtectedRecord previous = records.put(internalName,
                    new ProtectedRecord(internalName, classVersion, index, classId, classSalt,
                            plainSize, metadataHash, nonce, ciphertext));
            if (previous != null) {
                throw new IOException("duplicate protected class: " + internalName);
            }
        }
        if (in.read() != -1) {
            throw new IOException("trailing protected class container data");
        }
        return new ProtectedContainer(records, modId, modVersion, buildId, containerId);
    }

    private static int readUnsignedShort(DataInputStream in, String label) throws IOException {
        try {
            return in.readUnsignedShort();
        } catch (EOFException e) {
            throw new EOFException("truncated " + label);
        }
    }

    private static byte[] readExact(DataInputStream in, int length, String label) throws IOException {
        byte[] value = in.readNBytes(length);
        if (value.length != length) {
            throw new EOFException("truncated " + label);
        }
        return value;
    }

    private static String decodeUtf8(byte[] bytes) throws IOException {
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException e) {
            throw new IOException("malformed UTF-8 class name", e);
        }
    }
}
