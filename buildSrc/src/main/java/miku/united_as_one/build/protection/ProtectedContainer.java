package miku.united_as_one.build.protection;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.GeneralSecurityException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.Arrays;

/** Immutable parsed container used for build-time verification. */
public final class ProtectedContainer {
    private final Map<String, ProtectedRecord> records;
    private final String modId;
    private final String modVersion;
    private final String buildId;
    private final byte[] containerId;

    ProtectedContainer(Map<String, ProtectedRecord> records, String modId, String modVersion,
                       String buildId, byte[] containerId) {
        this.records = Collections.unmodifiableMap(new LinkedHashMap<>(records));
        this.modId = modId;
        this.modVersion = modVersion;
        this.buildId = buildId;
        this.containerId = containerId.clone();
    }

    public Set<String> names() {
        return records.keySet();
    }

    public ProtectedRecord record(String internalName) {
        ProtectedRecord record = records.get(internalName);
        if (record == null) {
            throw new IllegalArgumentException("missing protected class: " + internalName);
        }
        return record;
    }

    public String buildId() { return buildId; }
    public byte[] containerId() { return containerId.clone(); }

    public byte[] decrypt(String internalName, byte[] key) throws GeneralSecurityException {
        ContainerFormat.validateKey(key);
        ProtectedRecord record = record(internalName);
        byte[] classKey = HkdfSha256.derive(key, record.classSalt(), ContainerFormat.classKeyInfo(
                ContainerFormat.buildIdBytes(buildId), containerId, record.classId(), record.entryIndex()));
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        try {
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(classKey, "AES"),
                    new GCMParameterSpec(128, record.nonce()));
            cipher.updateAAD(ContainerFormat.aad(record.classVersion(), buildId, containerId,
                    record.classId(), record.classSalt(), record.entryIndex(), record.plainSize(),
                    record.ciphertext().length, record.metadataHash()));
            byte[] plain = cipher.doFinal(record.ciphertext());
            if (plain.length != record.plainSize()) throw new GeneralSecurityException("plaintext size mismatch");
            return plain;
        } finally {
            Arrays.fill(classKey, (byte) 0);
        }
    }
}
