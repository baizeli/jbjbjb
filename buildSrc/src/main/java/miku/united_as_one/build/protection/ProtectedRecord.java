package miku.united_as_one.build.protection;

import java.nio.ByteBuffer;
import java.util.Objects;

public final class ProtectedRecord {
    private final String internalName;
    private final int classVersion;
    private final int entryIndex;
    private final byte[] classId;
    private final byte[] classSalt;
    private final int plainSize;
    private final byte[] metadataHash;
    private final byte[] nonce;
    private final byte[] ciphertext;

    ProtectedRecord(String internalName, int classVersion, int entryIndex, byte[] classId,
                    byte[] classSalt, int plainSize, byte[] metadataHash, byte[] nonce, byte[] ciphertext) {
        this.internalName = Objects.requireNonNull(internalName, "internalName");
        this.classVersion = classVersion;
        this.entryIndex = entryIndex;
        this.classId = classId.clone();
        this.classSalt = classSalt.clone();
        this.plainSize = plainSize;
        this.metadataHash = metadataHash.clone();
        this.nonce = nonce.clone();
        this.ciphertext = ciphertext.clone();
    }

    public String internalName() {
        return internalName;
    }

    public int classVersion() {
        return classVersion;
    }

    public int entryIndex() { return entryIndex; }
    public byte[] classId() { return classId.clone(); }
    public byte[] classSalt() { return classSalt.clone(); }
    public int plainSize() { return plainSize; }
    public byte[] metadataHash() { return metadataHash.clone(); }

    public byte[] nonce() {
        return nonce.clone();
    }

    public byte[] ciphertext() {
        return ciphertext.clone();
    }

    public byte[] encodedPayload() {
        return ByteBuffer.allocate(ContainerFormat.NONCE_SIZE + Integer.BYTES + ciphertext.length)
                .put(nonce)
                .putInt(ciphertext.length)
                .put(ciphertext)
                .array();
    }
}
