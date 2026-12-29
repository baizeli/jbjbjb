package miku.united_as_one.core.protection;

import java.io.*;
import java.nio.charset.*;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.util.*;

/** Verifies the signed inventory once and authenticates each shard when first opened. */
public final class ProtectedManifestVerifier {
    private static final int MAGIC = 0x4747534e; // GGSN
    private static final int MAX_ENTRIES = 65_535;
    private final Map<String, Entry> entries;
    private record Entry(long size, byte[] hash) {}

    private ProtectedManifestVerifier(Map<String, Entry> entries) {
        this.entries = Collections.unmodifiableMap(new LinkedHashMap<>(entries));
    }

    public static ProtectedManifestVerifier load(ProtectionManifest properties) throws IOException {
        byte[] manifest;
        byte[] signature;
        try (InputStream input = ProtectionResource.open("/" + properties.inventoryPath())) {
            manifest = input.readNBytes(ProtectionProtocol.MAX_CONTAINER_SIZE + 1);
        }
        try (InputStream input = ProtectionResource.open("/" + properties.signaturePath())) {
            signature = input.readNBytes(65);
        }
        if (manifest.length > ProtectionProtocol.MAX_CONTAINER_SIZE || signature.length != 64)
            throw new IOException("invalid signed protection manifest size");
        try {
            Signature verifier = Signature.getInstance("Ed25519");
            verifier.initVerify(KeyFactory.getInstance("Ed25519").generatePublic(
                    new X509EncodedKeySpec(ProtectionTrustAnchor.publicKey())));
            verifier.update(manifest);
            if (!verifier.verify(signature)) throw new IOException("protected manifest signature mismatch");
        } catch (GeneralSecurityException e) {
            throw new IOException("cannot verify protected manifest signature", e);
        }
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(manifest));
        if (in.readInt() != MAGIC || in.readUnsignedShort() != ProtectionProtocol.VERSION
                || in.readUnsignedShort() != 0) throw new IOException("invalid signed protection manifest header");
        String buildId = HexFormat.of().formatHex(in.readNBytes(ProtectionProtocol.BUILD_ID_SIZE));
        int edition = in.readUnsignedByte();
        if (!buildId.equals(properties.buildId()) || edition != (properties.nativeUi() ? 1 : 2))
            throw new IOException("signed protection manifest identity mismatch");
        int count = in.readInt();
        if (count < 1 || count > MAX_ENTRIES) throw new IOException("invalid signed payload count");
        Map<String, Entry> entries = new LinkedHashMap<>();
        String previous = null;
        for (int i = 0; i < count; i++) {
            int pathLength = in.readUnsignedShort();
            String path = decode(in.readNBytes(pathLength));
            if (pathLength < 1 || path.startsWith("/") || path.contains("..") || path.contains("\\")
                    || (previous != null && previous.compareTo(path) >= 0))
                throw new IOException("invalid or unsorted signed payload path");
            previous = path;
            long size = in.readLong();
            byte[] hash = in.readNBytes(32);
            if (size < 0 || size > ProtectionProtocol.MAX_CONTAINER_SIZE || hash.length != 32)
                throw new IOException("invalid signed payload metadata");
            entries.put(path, new Entry(size, hash));
        }
        if (in.read() != -1) throw new IOException("trailing signed protection manifest data");
        ProtectedManifestVerifier result = new ProtectedManifestVerifier(entries);
        result.require(ProtectionResource.BOOTSTRAP_PATH);
        result.require(properties.classIndexPath());
        result.require(properties.windowsPath());
        if (entries.keySet().stream().anyMatch(path -> path.endsWith(".so")))
            throw new IOException("signed inventory contains unsupported Linux SO");
        if (properties.nativeUi()) result.require(properties.corePath());
        else if (entries.keySet().stream().anyMatch(path -> path.endsWith("/genesis_core.dll")))
            throw new IOException("pure-Java signed inventory contains genesis_core.dll");
        return result;
    }

    public InputStream open(String path) throws IOException {
        Entry expected = require(path);
        byte[] value;
        try (InputStream input = ProtectionResource.open("/" + path)) {
            value = input.readNBytes(Math.toIntExact(expected.size() + 1));
        }
        if (value.length != expected.size()) throw new IOException("signed payload length mismatch: " + path);
        try {
            if (!MessageDigest.isEqual(expected.hash(), MessageDigest.getInstance("SHA-256").digest(value)))
                throw new IOException("signed payload hash mismatch: " + path);
        } catch (NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
        return new ByteArrayInputStream(value);
    }

    public void verifyBootstrap() throws IOException {
        for (String path : entries.keySet()) {
            // Class-container shards remain lazy and are authenticated when opened. Everything
            // else is checked once during startup, including textures and nested JarJar payloads.
            if (!path.startsWith("assets/genius_genesis/textures/misc/")) {
                try (InputStream ignored = open(path)) { }
            }
        }
    }

    /** Full acceptance-test path; normal startup keeps PNG verification lazy. */
    public void verifyAll() throws IOException {
        for (String path : entries.keySet()) {
            try (InputStream ignored = open(path)) { }
        }
    }

    private Entry require(String path) throws IOException {
        Entry value = entries.get(path);
        if (value == null) throw new IOException("unsigned required payload: " + path);
        return value;
    }
    private static String decode(byte[] bytes) throws IOException {
        try {
            return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(java.nio.ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) { throw new IOException("malformed signed payload path", e); }
    }
}
