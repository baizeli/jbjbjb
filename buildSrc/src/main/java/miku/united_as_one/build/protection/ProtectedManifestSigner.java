package miku.united_as_one.build.protection;

import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.*;

/** Creates a deterministic signed inventory. The private key is read only for this call. */
public final class ProtectedManifestSigner {
    public static final int MAGIC = 0x4747534e; // GGSN
    private ProtectedManifestSigner() {}
    public record SignedManifest(byte[] manifest, byte[] signature) {
        public SignedManifest { manifest = manifest.clone(); signature = signature.clone(); }
        @Override public byte[] manifest() { return manifest.clone(); }
        @Override public byte[] signature() { return signature.clone(); }
    }

    public static SignedManifest sign(Map<String, byte[]> payloads, String buildId,
                                      String edition, Path privateKey) throws IOException {
        Objects.requireNonNull(payloads, "payloads");
        byte[] encodedKey = Files.readAllBytes(privateKey);
        try {
            PrivateKey key = KeyFactory.getInstance("Ed25519").generatePrivate(new PKCS8EncodedKeySpec(encodedKey));
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeInt(MAGIC); out.writeShort(ContainerFormat.VERSION); out.writeShort(0);
            out.write(ContainerFormat.buildIdBytes(buildId));
            out.writeByte(switch (edition) {
                case "native-protected" -> 1;
                case "pure-java-protected" -> 2;
                default -> throw new IllegalArgumentException("invalid protected edition");
            });
            out.writeInt(payloads.size());
            for (String path : new TreeSet<>(payloads.keySet())) {
                if (path.startsWith("/") || path.contains("..") || path.contains("\\"))
                    throw new IOException("unsafe signed payload path: " + path);
                byte[] name = ContainerFormat.utf8("signed path", path);
                byte[] payload = Objects.requireNonNull(payloads.get(path), path);
                out.writeShort(name.length); out.write(name); out.writeLong(payload.length);
                out.write(MessageDigest.getInstance("SHA-256").digest(payload));
            }
            out.flush();
            byte[] manifest = bytes.toByteArray();
            Signature signer = Signature.getInstance("Ed25519");
            signer.initSign(key); signer.update(manifest);
            return new SignedManifest(manifest, signer.sign());
        } catch (GeneralSecurityException e) {
            throw new IOException("cannot sign protected build inventory", e);
        } finally {
            Arrays.fill(encodedKey, (byte) 0);
        }
    }
}
