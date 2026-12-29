import java.io.*;
import java.net.URLClassLoader;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;

/** Tests the actual distributed Native library against every record, without Minecraft or a key. */
public final class ProtectedArtifactNativeProbe {
    public static void main(String[] args) throws Exception {
        if (args.length != 2) throw new IllegalArgumentException("archive report");
        Path archive = Path.of(args[0]).toAbsolutePath();
        boolean windows = System.getProperty("os.name").startsWith("Windows");
        if (!windows && !System.getProperty("os.name").equals("Linux")) throw new IOException("unsupported host");
        if (!Set.of("amd64", "x86_64").contains(System.getProperty("os.arch"))) throw new IOException("x86-64 required");
        String platform = windows ? "windows" : "linux";
        long started = System.nanoTime();
        try (ZipFile zip = new ZipFile(archive.toFile());
             URLClassLoader loader = new URLClassLoader(new java.net.URL[]{archive.toUri().toURL(),
                     ProtectedArtifactNativeProbe.class.getProtectionDomain().getCodeSource().getLocation()}, ClassLoader.getPlatformClassLoader())) {
            Class<?> resourceType = Class.forName("miku.united_as_one.core.protection.ProtectionResource", true, loader);
            Object descriptor = resourceType.getMethod("descriptor").invoke(null);
            Class<?> descriptorType = descriptor.getClass();
            String buildId = HexFormat.of().formatHex((byte[]) descriptorType.getMethod("buildId").invoke(descriptor));
            String classIndexPath = (String) descriptorType.getMethod("classIndex").invoke(descriptor);
            Class<?> manifestType = Class.forName("miku.united_as_one.core.protection.ProtectionManifest", true, loader);
            Object parsedManifest = manifestType.getMethod("load", descriptorType).invoke(null, descriptor);
            Class<?> signedVerifier = Class.forName("miku.united_as_one.core.protection.ProtectedManifestVerifier", true, loader);
            Object verifiedInventory = signedVerifier.getMethod("load", manifestType).invoke(null, parsedManifest);
            signedVerifier.getMethod("verifyAll").invoke(verifiedInventory);
            long inventoryVerified = System.nanoTime();
            Object selectedNative = null;
            for (Object entry : (List<?>) descriptorType.getMethod("natives").invoke(descriptor)) {
                Class<?> type = entry.getClass();
                if ((int) type.getMethod("kind").invoke(entry) == 1
                        && (int) type.getMethod("platform").invoke(entry) == (windows ? 1 : 2)) {
                    selectedNative = entry; break;
                }
            }
            if (selectedNative == null) throw new IOException("platform Native entry is missing");
            Class<?> nativeType = selectedNative.getClass();
            String nativePath = (String) nativeType.getMethod("path").invoke(selectedNative);
            String file = Path.of(nativePath).getFileName().toString();
            byte[] library = read(zip, nativePath, 64 * 1024 * 1024);
            String hash = hash(library);
            if (!MessageDigest.isEqual(HexFormat.of().parseHex(hash),
                    (byte[]) nativeType.getMethod("sha256").invoke(selectedNative))) throw new IOException("Native hash mismatch");
            Path directory = Path.of(System.getProperty("java.io.tmpdir"), "genius-genesis", "verification", hash);
            Files.createDirectories(directory);
            Path nativeFile = directory.resolve(file);
            if (!Files.isRegularFile(nativeFile) || !hash(Files.readAllBytes(nativeFile)).equals(hash)) {
                Path temporary = Files.createTempFile(directory, "native-", ".tmp");
                try { Files.write(temporary, library); Files.move(temporary, nativeFile, StandardCopyOption.REPLACE_EXISTING); }
                finally { Files.deleteIfExists(temporary); }
            }
            // System.load must run in the bridge's loader, not this harness's loader.
            Class<?> loadHelper = Class.forName("miku.united_as_one.core.protection.NativeClassDecryptor", true, loader);
            Class.forName(ProtectedArtifactNativeProbe.class.getName() + "$LibraryLoader", true, loader)
                    .getMethod("load", String.class).invoke(null, nativeFile.toString());
            if (!loadHelper.getMethod("buildId").invoke(null).equals(buildId)
                    || !loadHelper.getMethod("protocolVersion").invoke(null).equals(2)) throw new IOException("Native identity mismatch");
            Class<?> indexType = Class.forName("miku.united_as_one.core.protection.ProtectedClassIndex", true, loader);
            Object index = indexType.getMethod("load", InputStream.class).invoke(null,
                    new ByteArrayInputStream(read(zip, classIndexPath, 512 * 1024 * 1024)));
            if (!indexType.getMethod("buildId").invoke(index).equals(buildId))
                throw new IOException("container build identity mismatch");
            Class<?> protocol = Class.forName("miku.united_as_one.core.protection.ProtectionProtocol", true, loader);
            var aadMethod = protocol.getMethod("classAad", int.class, String.class, byte[].class,
                    byte[].class, byte[].class, int.class, int.class, int.class, byte[].class);
            var decrypt = loadHelper.getMethod("decrypt", byte[].class, byte[].class);
            Set<?> names = (Set<?>) indexType.getMethod("internalNames").invoke(index);
            if (names.isEmpty()) throw new IOException("no protected classes");
            boolean tamperTested = false;
            for (Object name : names) {
                byte[] payload = (byte[]) indexType.getMethod("encryptedRecord", String.class).invoke(index, name);
                byte[] aad = (byte[]) aadMethod.invoke(null, 61,
                        indexType.getMethod("buildId").invoke(index), indexType.getMethod("containerId").invoke(index),
                        indexType.getMethod("classId", String.class).invoke(index, name),
                        indexType.getMethod("classSalt", String.class).invoke(index, name),
                        indexType.getMethod("entryIndex", String.class).invoke(index, name),
                        indexType.getMethod("plainSize", String.class).invoke(index, name), payload.length - 16,
                        indexType.getMethod("metadataHash", String.class).invoke(index, name));
                byte[] plain = (byte[]) decrypt.invoke(null, aad, payload);
                try {
                    if (plain.length < 8 || ByteBuffer.wrap(plain).getInt() != 0xcafebabe || ByteBuffer.wrap(plain).getShort(6) != 61)
                        throw new IOException("invalid restored class");
                } finally { Arrays.fill(plain, (byte) 0); }
                if (!tamperTested) {
                    payload[payload.length - 1] ^= 1;
                    expectAuthenticationFailure(decrypt, aad, payload);
                    payload[payload.length - 1] ^= 1; aad[0] ^= 1;
                    expectAuthenticationFailure(decrypt, aad, payload);
                    tamperTested = true;
                }
            }
            long classesVerified = System.nanoTime();
            int textures = 0;
            Class<?> chunks = Class.forName("miku.united_as_one.core.protection.ProtectedPngChunks", true, loader);
            Class<?> textureRecord = Class.forName("miku.united_as_one.core.protection.ProtectedTextureRecord", true, loader);
            for (var entries = zip.entries(); entries.hasMoreElements();) {
                String name = entries.nextElement().getName();
                if (!name.startsWith("assets/genius_genesis/textures/") || !name.endsWith(".png")) continue;
                byte[] encoded = read(zip, name, 64 * 1024 * 1024);
                Map<?, ?> records = (Map<?, ?>) chunks.getMethod("readOptional", byte[].class).invoke(null, encoded);
                byte[] encrypted = (byte[]) records.get(3);
                if (encrypted == null) continue;
                byte[] png = (byte[]) textureRecord.getMethod("decrypt", byte[].class, String.class)
                        .invoke(null, encrypted, name);
                try {
                    if (png.length < 8 || ByteBuffer.wrap(png).getLong() != 0x89504e470d0a1a0aL) throw new IOException("invalid restored texture");
                } finally { Arrays.fill(png, (byte) 0); }
                textures++;
            }
            long texturesVerified = System.nanoTime();
            Properties result = new Properties(); result.setProperty("result", "PASS");
            result.setProperty("kind", "native"); result.setProperty("platform", platform);
            result.setProperty("javaMajor", System.getProperty("java.specification.version"));
            result.setProperty("artifactSha256", hash(Files.readAllBytes(archive)));
            result.setProperty("protectedClasses", Integer.toString(names.size())); result.setProperty("protectedTextures", Integer.toString(textures));
            result.setProperty("inventoryVerifyMs", millis(started, inventoryVerified));
            result.setProperty("classDecryptMs", millis(inventoryVerified, classesVerified));
            result.setProperty("textureDecryptMs", millis(classesVerified, texturesVerified));
            result.setProperty("totalMs", millis(started, texturesVerified));
            result.setProperty("usedHeapMiB", Long.toString((Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024 * 1024)));
            Path report = Path.of(args[1]).toAbsolutePath(); Files.createDirectories(report.getParent());
            try (var out = Files.newOutputStream(report)) { result.store(out, "Native authentication of actual protected artifact"); }
            System.out.println("ARTIFACT_NATIVE_PASS platform=" + platform + " java=" + System.getProperty("java.version")
                    + " classes=" + names.size() + " textures=" + textures);
        }
    }
    private static void expectAuthenticationFailure(java.lang.reflect.Method method, byte[] aad, byte[] payload) throws Exception {
        try { method.invoke(null, aad, payload); throw new AssertionError("tampering accepted"); }
        catch (java.lang.reflect.InvocationTargetException expected) {
            if (!(expected.getCause() instanceof SecurityException)) throw expected;
        }
    }
    private static byte[] read(ZipFile zip, String name, int max) throws IOException {
        ZipEntry entry = zip.getEntry(name);
        if (entry == null || entry.getSize() > max) throw new IOException("missing/oversized " + name);
        try (InputStream in = zip.getInputStream(entry)) {
            byte[] data = in.readNBytes(max + 1); if (data.length > max) throw new IOException("oversized " + name); return data;
        }
    }
    private static String hash(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
    private static String millis(long start, long end) { return String.format(Locale.ROOT, "%.3f", (end - start) / 1_000_000.0); }
    public static final class LibraryLoader {
        public static void load(String path) { System.load(path); }
    }
}
