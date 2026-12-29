package miku.united_as_one.core.protection;

import java.io.*;
import java.util.Map;
import java.util.Arrays;

/** Native-only bootstrap. No business/client classes are loaded here. */
public final class ProtectionRuntime {
    private static ProtectedClassTransformer transformer;
    private static ProtectionException failure;
    private ProtectionRuntime() {}

    public static boolean isProtectedArtifact() {
        return ProtectionResource.isProtectedArtifact();
    }

    public static synchronized ProtectedClassTransformer classTransformer() {
        if (failure != null) throw failure;
        if (transformer != null) return transformer;
        if (!isProtectedArtifact()) return null;
        try {
            ProtectionManifest manifest = ProtectionManifest.load(ProtectionResource.descriptor());
            ProtectedManifestVerifier signedInventory = ProtectedManifestVerifier.load(manifest);
            try (InputStream ignored = signedInventory.open(ProtectionResource.BOOTSTRAP_PATH)) { }
            signedInventory.verifyBootstrap();
            ProtectedClassIndex index;
            try (InputStream source = signedInventory.open(manifest.classIndexPath())) {
                index = ProtectedClassIndex.load(source, signedInventory::open);
            }
            if (index.internalNames().isEmpty()) throw new IOException("empty protected class index");
            if (!manifest.buildId().equals(index.buildId()))
                throw new ProtectionException("protected container build identifier mismatch");
            ProtectedPngShardReader.ensureLinked();
            ProtectedGlslCarrierReader.ensureLinked();
            ProtectedTextureRecord.ensureLinked();
            ProtectionPlatform platform = ProtectionPlatform.detect(
                    System.getProperty("os.name", ""), System.getProperty("os.arch", ""));
            ProtectionNativeLoader.load(platform, manifest.nativePath(platform), manifest.nativeSha256(platform));
            if (NativeClassDecryptor.protocolVersion() != ProtectionProtocol.VERSION)
                throw new ProtectionException("Native protection protocol mismatch");
            if (!manifest.buildId().equals(NativeClassDecryptor.buildId()))
                throw new ProtectionException("Native protection build identifier mismatch");
            ProtectionDecryptor decryptor = new ProtectionDecryptor(manifest.modId(), manifest.modVersion(),
                    index.buildId(), index.containerId());
            transformer = new ProtectedClassTransformer(index.internalNames(),
                    name -> decryptor.decryptClass(name, index.entryIndex(name), index.classId(name),
                            index.classSalt(name), index.plainSize(name), index.metadataHash(name),
                            index.encryptedRecord(name)));
            if (manifest.probe()) System.err.println("GENESIS_PROTECTION native=loaded protocol="
                    + ProtectionProtocol.VERSION + " targets=" + index.internalNames().size());
            return transformer;
        } catch (Exception | LinkageError e) {
            failure = new ProtectionException("Unable to initialize Native protection", e);
            throw failure;
        }
    }

    /** Called through the SERVICE-layer bridge; never loads a second copy of JNI in GAME. */
    public static byte[] decodeTexture(byte[] carrierPng, String logicalPath) throws IOException {
        validateTexturePath(logicalPath);
        if (classTransformer() == null) throw new IOException("texture marker outside a protected artifact");
        try {
            Map<Integer, byte[]> records = ProtectedPngChunks.read(carrierPng);
            byte[] record = records.get(ProtectedPngChunks.TEXTURE_DATA);
            if (record == null) throw new IOException("protected texture record is missing");
            return ProtectedTextureRecord.decrypt(record, logicalPath);
        } finally { Arrays.fill(carrierPng, (byte) 0); }
    }

    // Keep this validation in SERVICE: NativeTextureResources is loaded in GAME by the resource Mixin.
    private static void validateTexturePath(String path) throws IOException {
        if (path == null || !path.matches("assets/genius_genesis/textures/[\\p{L}\\p{N}_./-]+\\.png")
                || path.contains("..") || path.contains("//")) {
            throw new IOException("invalid protected texture path");
        }
    }
}
