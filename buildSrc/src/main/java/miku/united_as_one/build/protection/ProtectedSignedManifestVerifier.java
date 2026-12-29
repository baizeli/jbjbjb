package miku.united_as_one.build.protection;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.util.*;

/** Full build-time verification of the Ed25519 inventory and every signed payload. */
final class ProtectedSignedManifestVerifier {
    private static final byte[] PUBLIC_KEY = Base64.getDecoder().decode(
            "MCowBQYDK2VwAyEAIrrqyrKmgrWfPXze0H6pY/ffjJPSkwcgwopj3n7BJRs=");
    @FunctionalInterface interface Loader { byte[] load(String path) throws IOException; }
    private ProtectedSignedManifestVerifier() {}

    static Set<String> verify(byte[] manifest, byte[] signature, String buildId,
                              String edition, Loader loader) throws IOException {
        try {
            Signature verifier = Signature.getInstance("Ed25519");
            verifier.initVerify(KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(PUBLIC_KEY)));
            verifier.update(manifest);
            if (signature.length != 64 || !verifier.verify(signature))
                throw new IOException("protected inventory signature mismatch");
        } catch (GeneralSecurityException e) { throw new IOException("cannot verify protected inventory", e); }
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(manifest));
        if (in.readInt() != ProtectedManifestSigner.MAGIC || in.readUnsignedShort() != ContainerFormat.VERSION
                || in.readUnsignedShort() != 0
                || !ContainerFormat.buildId(in.readNBytes(ContainerFormat.BUILD_ID_SIZE)).equals(buildId)
                || in.readUnsignedByte() != (edition.equals("native-protected") ? 1 : 2))
            throw new IOException("signed protected inventory identity mismatch");
        int count = in.readInt();
        if (count < 1 || count > ContainerFormat.MAX_RECORDS) throw new IOException("invalid signed payload count");
        Set<String> paths = new LinkedHashSet<>(); String previous = null;
        for (int i = 0; i < count; i++) {
            int length = in.readUnsignedShort();
            String path = new String(in.readNBytes(length), StandardCharsets.UTF_8);
            long size = in.readLong(); byte[] expected = in.readNBytes(32);
            if (length < 1 || size < 0 || size > ContainerFormat.MAX_CONTAINER_SIZE || expected.length != 32
                    || path.startsWith("/") || path.contains("..") || path.contains("\\")
                    || (previous != null && previous.compareTo(path) >= 0) || !paths.add(path))
                throw new IOException("invalid signed payload entry");
            previous = path;
            byte[] actual = loader.load(path);
            try {
                if (actual.length != size || !MessageDigest.isEqual(expected,
                        MessageDigest.getInstance("SHA-256").digest(actual)))
                    throw new IOException("signed payload mismatch: " + path);
            } catch (NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
        }
        if (in.read() != -1) throw new IOException("trailing signed inventory data");
        return Set.copyOf(paths);
    }
}
