package miku.united_as_one.build.protection;

import org.objectweb.asm.ClassReader;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.jar.Manifest;
import java.util.zip.*;

/** Static validation without a key. Build-time encryption additionally checks original-to-skeleton leakage. */
public final class ProtectedArchiveVerifier {
    private static final String BUSINESS = "miku/united_as_one/genesis/";
    private static final String TEXTURES = "assets/genius_genesis/textures/";
    private static final String BOOTSTRAP_PNG = "assets/genius_genesis/textures/misc/white.png";
    private static final String ELDRITCH_ROOT = "miku/united_as_one/genesis/api/spell/eldritch/";
    private ProtectedArchiveVerifier() {}

    public static Map<String, String> verify(Path archive, boolean requireRelease) throws IOException {
        try (ZipFile zip = new ZipFile(archive.toFile())) {
            Set<String> names = new HashSet<>();
            long total = 0;
            for (var entries = zip.entries(); entries.hasMoreElements();) {
                ZipEntry entry = entries.nextElement(); String name = entry.getName();
                if (!names.add(name) || name.startsWith("/") || name.contains("..") || name.contains("\\"))
                    throw new IOException("duplicate or unsafe archive entry: " + name);
                if (name.matches("(?i).*\\.(java|kt|pdb|hpp|h|cpp|c|class~)$")
                        || name.endsWith("/key.properties") || name.endsWith("/selftest.properties")
                        || name.matches("(?i)META-INF/[^/]+\\.(SF|RSA|DSA|EC)"))
                    throw new IOException("source, secret, test input or stale signature in protected JAR: " + name);
                if (entry.getSize() < 0 || (total += entry.getSize()) > 1024L * 1024 * 1024)
                    throw new IOException("protected archive exceeds expanded size limit");
            }
            if (names.stream().anyMatch(name -> name.startsWith("protection/") || name.equals("manifest.properties")))
                throw new IOException("legacy visible protection metadata must not be published");
            if (names.stream().anyMatch(name -> name.endsWith(".sb")
                    || name.matches("lib/(genesis_.*\\.dll|libgenesis_.*\\.so)")))
                throw new IOException("legacy protected resource layout must not be published");
            Map<Integer, byte[]> bootstrapRecords = ProtectedPngChunks.read(
                    read(zip, BOOTSTRAP_PNG, 128 * 1024 * 1024));
            byte[] bootstrapBytes = bootstrapRecords.get(ProtectedPngChunks.BOOTSTRAP);
            if (bootstrapBytes == null) throw new IOException("bootstrap PNG descriptor is missing");
            ProtectionBootstrapDescriptor.Descriptor descriptor = ProtectionBootstrapDescriptor.decode(bootstrapBytes);
            String mode = descriptor.probe() ? "probe" : "release";
            String id = HexFormat.of().formatHex(descriptor.buildId());
            String edition = descriptor.edition() == 1 ? "native-protected" : "pure-java-protected";
            String classIndexPath = descriptor.classIndex();
            if (requireRelease && descriptor.probe()) throw new IOException("non-release protected artifact");
            boolean hasGenesisCore = names.contains(ELDRITCH_ROOT + "genesis_core.dll");
            if (edition.equals("native-protected") != hasGenesisCore)
                throw new IOException("protected edition contains the wrong UI Native library set");
            Set<String> signedPaths = ProtectedSignedManifestVerifier.verify(
                    read(zip, descriptor.inventory(), ContainerFormat.MAX_CONTAINER_SIZE),
                    read(zip, descriptor.signature(), 64), id, edition,
                    path -> read(zip, path, ContainerFormat.MAX_CONTAINER_SIZE));
            if (!signedPaths.contains(classIndexPath)
                    || !signedPaths.contains(BOOTSTRAP_PNG))
                throw new IOException("signed inventory omits required protection metadata");
            for (String name : names) {
                if (name.startsWith("META-INF/jarjar/") && !signedPaths.contains(name))
                    throw new IOException("unsigned JarJar payload: " + name);
                if (name.startsWith("data/genius_genesis/genius_genesis_config/item_shader_effects/")
                        && !signedPaths.contains(name))
                    throw new IOException("unsigned item shader-effect configuration: " + name);
            }
            if (!names.contains(classIndexPath) || !names.contains(descriptor.inventory()) || !names.contains(descriptor.signature())
                    || Set.of(classIndexPath, descriptor.inventory(), descriptor.signature()).size() != 3)
                throw new IOException("randomized protection metadata mapping is not one-to-one");
            boolean release = "release".equals(mode);
            String service = new String(read(zip, "META-INF/services/cpw.mods.modlauncher.api.ITransformationService", 4096), StandardCharsets.UTF_8).trim();
            if (!service.equals("miku.united_as_one.core.GenesisTransformationService")) throw new IOException("unexpected service declaration");
            for (String bootstrap : List.of("miku/united_as_one/core/GenesisTransformationService.class",
                    "miku/united_as_one/core/protection/ServiceModCompatibility.class",
                    "miku/united_as_one/core/protection/NativeClassDecryptor.class")) {
                if (!names.contains(bootstrap)) throw new IOException("missing bootstrap class: " + bootstrap);
            }
            ProtectedShardIndexReader.Result protectedIndex = ProtectedShardIndexReader.read(
                    read(zip, classIndexPath, ContainerFormat.MAX_CONTAINER_SIZE),
                    descriptor.modId(), descriptor.modVersion(), id,
                    path -> read(zip, path, 128 * 1024 * 1024));
            Set<String> protectedNames = protectedIndex.records().keySet();
            if (protectedNames.isEmpty()) throw new IOException("empty protected class index");
            if (protectedIndex.shardPaths().size() < 8 || protectedIndex.shardPaths().size() > ContainerFormat.MAX_RECORDS)
                throw new IOException("protected build must reference every available misc PNG carrier");
            Set<String> nonces = new HashSet<>();
            Set<String> found = new HashSet<>();
            for (String name : protectedNames) {
                if (!name.startsWith(BUSINESS)) throw new IOException("protected bootstrap or third-party class: " + name);
                nonces.add(HexFormat.of().formatHex(protectedIndex.records().get(name).nonce()));
            }
            int textures = 0;
            for (String entry : names) {
                if (entry.endsWith(".class") && !entry.startsWith("META-INF/versions/")) {
                    byte[] bytes = read(zip, entry, ContainerFormat.MAX_CLASS_CIPHERTEXT_SIZE);
                    ClassReader reader = new ClassReader(bytes);
                    String owner = reader.getClassName();
                    if (!owner.startsWith(BUSINESS)) continue;
                    if (!entry.equals(owner + ".class")) throw new IOException("business class stored under an unexpected entry");
                    if (release && !protectedNames.contains(owner)) throw new IOException("unprotected business class: " + owner);
                    if (!protectedNames.contains(owner)) continue;
                    if (reader.readShort(6) != ContainerFormat.CLASS_VERSION || !ClassLeakScanner.scan(bytes, bytes).clean())
                        throw new IOException("non-skeleton protected class: " + owner);
                    found.add(owner);
                }
                if (entry.startsWith(TEXTURES) && entry.endsWith(".png")) {
                    byte[] bytes = read(zip, entry, 128 * 1024 * 1024);
                    Map<Integer, byte[]> records = ProtectedPngChunks.readOptional(bytes);
                    byte[] texture = records.get(ProtectedPngChunks.TEXTURE_DATA);
                    if (texture == null) { if (release) throw new IOException("plaintext release texture: " + entry); continue; }
                    if (!signedPaths.contains(entry))
                        throw new IOException("encrypted texture is absent from signed inventory: " + entry);
                    verifyTexture(texture, entry, nonces);
                    textures++;
                }
            }
            if (!found.equals(protectedNames)) throw new IOException("class/container mapping is not one-to-one");
            if (!names.containsAll(protectedIndex.shardPaths())) throw new IOException("protected PNG shard is missing");
            if (!signedPaths.containsAll(protectedIndex.shardPaths())) throw new IOException("unsigned protected class carrier");
            long glslCarriers = protectedIndex.shardPaths().stream()
                    .filter(path -> path.endsWith(".vsh") || path.endsWith(".fsh")).count();
            if (release && glslCarriers < 2) throw new IOException("release is missing GLSL class carriers");
            if (textures > 0) {
                Manifest manifest = new Manifest(new ByteArrayInputStream(read(zip, "META-INF/MANIFEST.MF", 64 * 1024)));
                String configs = manifest.getMainAttributes().getValue("MixinConfigs");
                if (!names.contains("genius_genesis.protection.mixins.json")
                        || !names.contains("miku/united_as_one/core/mixin/ProtectedResourceMixin.class"))
                    throw new IOException("encrypted textures have no runtime resource hook");
            }
            int libraries = 0;
            for (ProtectionBootstrapDescriptor.NativeEntry nativeEntry : descriptor.natives()) {
                boolean windows = nativeEntry.platform() == 1;
                byte[] bytes = read(zip, nativeEntry.path(), 64 * 1024 * 1024);
                if (!signedPaths.contains(nativeEntry.path())
                        || !NativeBinary.hash(bytes).equals(HexFormat.of().formatHex(nativeEntry.sha256())))
                    throw new IOException("Native checksum mismatch");
                if (nativeEntry.kind() == 1) NativeBinary.validate(bytes, windows, id);
                else if (!windows || !NativeBinary.peExportNames(bytes).equals(Set.of("JNI_OnLoad")))
                    throw new IOException("invalid genesis_core Native entry");
                libraries++;
            }
            if (libraries == 0) throw new IOException("missing Native library");
            Map<String, String> report = new LinkedHashMap<>();
            report.put("mode", mode); report.put("buildId", id);
            report.put("protectedClasses", Integer.toString(found.size())); report.put("protectedTextures", Integer.toString(textures));
            report.put("glslCarriers", Long.toString(glslCarriers));
            report.put("nativeLibraries", Integer.toString(libraries)); report.put("staticVerification", "PASS");
            report.put("vmp", "false");
            report.put("runtimeAcceptance", "NOT_TESTED");
            return report;
        } catch (IllegalArgumentException e) { throw new IOException("malformed protected archive", e); }
    }

    private static void verifyTexture(byte[] bytes, String path, Set<String> nonces) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
        if (in.readInt() != BuildTextureRecordFormat.MAGIC
                || in.readUnsignedShort() != BuildTextureRecordFormat.VERSION || in.readUnsignedShort() != 0)
            throw new IOException("invalid encrypted texture header");
        int length = in.readUnsignedShort();
        if (!Arrays.equals(in.readNBytes(length), path.getBytes(StandardCharsets.UTF_8))) throw new IOException("encrypted texture path mismatch");
        byte[] nonce = in.readNBytes(12);
        if (nonce.length != 12 || !nonces.add(HexFormat.of().formatHex(nonce))) throw new IOException("reused or truncated GCM nonce");
        int ciphertext = in.readInt();
        if (ciphertext < 16 || ciphertext != in.available()) throw new IOException("invalid encrypted texture length");
    }
    private static byte[] read(ZipFile zip, String name, int maximum) throws IOException {
        ZipEntry entry = zip.getEntry(name);
        if (entry == null || entry.isDirectory() || entry.getSize() > maximum) throw new IOException("missing or oversized entry: " + name);
        try (InputStream in = zip.getInputStream(entry)) {
            byte[] bytes = in.readNBytes(maximum + 1);
            if (bytes.length > maximum) throw new IOException("oversized entry: " + name);
            CRC32 crc = new CRC32(); crc.update(bytes);
            if (entry.getCrc() != crc.getValue()) throw new IOException("corrupt ZIP entry: " + name);
            return bytes;
        }
    }
}
