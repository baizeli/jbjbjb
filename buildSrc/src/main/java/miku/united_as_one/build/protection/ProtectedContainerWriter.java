package miku.united_as_one.build.protection;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.HashSet;

/** Creates a protected class container with a fresh nonce for every class. */
public final class ProtectedContainerWriter implements AutoCloseable {
    private final byte[] key;
    private final String modId;
    private final String modVersion;
    private final String buildId;
    private final byte[] containerId;
    private final SecureRandom random;
    private final Map<String, ProtectedRecord> records = new LinkedHashMap<>();
    private final Set<String> usedNonces = new HashSet<>();
    private final Set<String> usedClassIds = new HashSet<>();
    private boolean closed;
    private long encodedSize = 44;

    public ProtectedContainerWriter(byte[] key, String modId, String modVersion) {
        this(key, modId, modVersion, new SecureRandom());
    }

    public ProtectedContainerWriter(byte[] key, String modId, String modVersion, SecureRandom random) {
        this(key, modId, modVersion, java.util.UUID.randomUUID().toString().replace("-", ""), randomId(random), random);
    }

    public ProtectedContainerWriter(byte[] key, String modId, String modVersion, String buildId,
                                    byte[] containerId, SecureRandom random) {
        ContainerFormat.validateKey(key);
        ContainerFormat.utf8("modId", modId);
        ContainerFormat.utf8("modVersion", modVersion);
        this.key = key.clone();
        this.modId = modId;
        this.modVersion = modVersion;
        ContainerFormat.buildIdBytes(buildId);
        ContainerFormat.validateContainerId(containerId);
        this.buildId = buildId;
        this.containerId = containerId.clone();
        this.random = Objects.requireNonNull(random, "random");
        usedNonces.add(Base64.getEncoder().encodeToString(new byte[ContainerFormat.NONCE_SIZE])); // JNI build self-test
    }

    public void add(String internalName, int classVersion, byte[] plaintext) {
        requireOpen();
        ContainerFormat.validateInternalName(internalName);
        ContainerFormat.validateClassVersion(classVersion);
        Objects.requireNonNull(plaintext, "plaintext");
        if (records.size() >= ContainerFormat.MAX_RECORDS) {
            throw new IllegalStateException("protected class count exceeds format limit");
        }
        if (records.containsKey(internalName)) {
            throw new IllegalArgumentException("duplicate protected class: " + internalName);
        }
        if (plaintext.length > ContainerFormat.MAX_CLASS_CIPHERTEXT_SIZE - ContainerFormat.GCM_TAG_SIZE) {
            throw new IllegalArgumentException("class is too large: " + internalName);
        }
        long nextSize = encodedSize + 2L + internalName.getBytes(java.nio.charset.StandardCharsets.UTF_8).length
                + 2 + ContainerFormat.CLASS_ID_SIZE + ContainerFormat.CLASS_SALT_SIZE + 4
                + ContainerFormat.METADATA_HASH_SIZE + ContainerFormat.NONCE_SIZE + 4
                + plaintext.length + ContainerFormat.GCM_TAG_SIZE;
        if (nextSize > ContainerFormat.MAX_CONTAINER_SIZE)
            throw new IllegalArgumentException("protected class container exceeds 512 MiB");

        byte[] classId = uniqueClassId();
        byte[] classSalt = randomBytes(ContainerFormat.CLASS_SALT_SIZE);
        byte[] metadataHash = ContainerFormat.metadataHash(modId, modVersion, internalName);
        byte[] nonce = uniqueNonce();
        byte[] classKey = null;
        try {
            int entryIndex = records.size();
            classKey = HkdfSha256.derive(key, classSalt, ContainerFormat.classKeyInfo(
                    ContainerFormat.buildIdBytes(buildId), containerId, classId, entryIndex));
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(classKey, "AES"),
                    new GCMParameterSpec(128, nonce));
            int cipherSize = plaintext.length + ContainerFormat.GCM_TAG_SIZE;
            cipher.updateAAD(ContainerFormat.aad(classVersion, buildId, containerId, classId,
                    classSalt, entryIndex, plaintext.length, cipherSize, metadataHash));
            byte[] ciphertext = cipher.doFinal(plaintext);
            records.put(internalName, new ProtectedRecord(internalName, classVersion, entryIndex,
                    classId, classSalt, plaintext.length, metadataHash, nonce, ciphertext));
            encodedSize = nextSize;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("cannot encrypt protected class " + internalName, e);
        } finally {
            if (classKey != null) Arrays.fill(classKey, (byte) 0);
            Arrays.fill(metadataHash, (byte) 0);
        }
    }

    public byte[] finish() {
        requireOpen();
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeInt(ContainerFormat.MAGIC);
            out.writeShort(ContainerFormat.VERSION);
            out.writeShort(ContainerFormat.FLAGS);
            out.write(ContainerFormat.buildIdBytes(buildId));
            out.write(containerId);
            out.writeInt(records.size());
            for (ProtectedRecord record : records.values()) {
                byte[] name = record.internalName().getBytes(java.nio.charset.StandardCharsets.UTF_8);
                byte[] nonce = record.nonce();
                byte[] ciphertext = record.ciphertext();
                out.writeShort(name.length);
                out.write(name);
                out.writeShort(record.classVersion());
                out.write(record.classId());
                out.write(record.classSalt());
                out.writeInt(record.plainSize());
                out.write(record.metadataHash());
                out.write(nonce);
                out.writeInt(ciphertext.length);
                out.write(ciphertext);
            }
            out.flush();
            byte[] result = bytes.toByteArray();
            if (result.length > ContainerFormat.MAX_CONTAINER_SIZE) {
                throw new IllegalStateException("protected class container exceeds 512 MiB");
            }
            return result;
        } catch (IOException impossible) {
            throw new AssertionError(impossible);
        }
    }

    /** Also reserves texture nonces, so every encryption with this key shares one registry. */
    public byte[] reserveNonce() { requireOpen(); return uniqueNonce(); }

    private byte[] uniqueNonce() {
        for (int attempts = 0; attempts < 128; attempts++) {
            byte[] nonce = new byte[ContainerFormat.NONCE_SIZE];
            random.nextBytes(nonce);
            if (usedNonces.add(Base64.getEncoder().encodeToString(nonce))) {
                return nonce;
            }
        }
        throw new IllegalStateException("unable to generate a unique AES-GCM nonce");
    }

    private byte[] uniqueClassId() {
        for (int attempts = 0; attempts < 128; attempts++) {
            byte[] value = randomBytes(ContainerFormat.CLASS_ID_SIZE);
            if (usedClassIds.add(Base64.getEncoder().encodeToString(value))) return value;
        }
        throw new IllegalStateException("unable to generate a unique class identifier");
    }

    private byte[] randomBytes(int size) {
        byte[] value = new byte[size];
        random.nextBytes(value);
        return value;
    }

    private static byte[] randomId(SecureRandom random) {
        Objects.requireNonNull(random, "random");
        byte[] value = new byte[ContainerFormat.CONTAINER_ID_SIZE];
        random.nextBytes(value);
        return value;
    }

    private void requireOpen() {
        if (closed) {
            throw new IllegalStateException("container writer is closed");
        }
    }

    @Override
    public void close() {
        if (!closed) {
            Arrays.fill(key, (byte) 0);
            Arrays.fill(containerId, (byte) 0);
            closed = true;
        }
    }
}
