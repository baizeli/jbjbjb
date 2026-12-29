package miku.united_as_one.core.protection;

import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.HexFormat;
import java.util.Locale;

public final class ProtectionNativeLoader {
    private static Path loaded;
    private static String loadedHash;
    private static ProtectionPlatform loadedPlatform;
    private ProtectionNativeLoader() {}
    public static synchronized Path load(ProtectionPlatform platform, String resourcePath, String expectedSha256) throws IOException {
        if (platform == null) throw new NullPointerException("platform");
        if (expectedSha256 == null || !expectedSha256.matches("[0-9a-fA-F]{64}"))
            throw new IllegalArgumentException("expected SHA-256 must contain exactly 64 hexadecimal characters");
        String hash = expectedSha256.toLowerCase(Locale.ROOT);
        if (!resourcePath.equals(platform.resource().substring(1)))
            throw new ProtectionException("unexpected Native resource path");
        if (loaded != null) {
            if (!hash.equals(loadedHash) || platform != loadedPlatform)
                throw new ProtectionException("another Native protection build is already loaded");
            return loaded;
        }
        Path dir = Path.of(System.getProperty("java.io.tmpdir"), "genius-genesis", "protection", hash);
        Files.createDirectories(dir);
        Path target = dir.resolve(platform.resource().substring(platform.resource().lastIndexOf('/') + 1));
        if (!Files.isRegularFile(target) || !hash.equals(sha256(target))) {
            Path tmp = Files.createTempFile(dir, "native-", ".tmp");
            try (InputStream in = ProtectionResource.open("/" + resourcePath)) {
                Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
                if (!hash.equals(sha256(tmp))) throw new ProtectionException("Native checksum mismatch");
                try { Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
                catch (AtomicMoveNotSupportedException e) {
                    Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally { Files.deleteIfExists(tmp); }
        }
        System.load(target.toAbsolutePath().toString());
        loaded = target;
        loadedHash = hash;
        loadedPlatform = platform;
        return target;
    }
    private static String sha256(Path path) throws IOException {
        try {
            MessageDigest hash = MessageDigest.getInstance("SHA-256");
            try (InputStream in = Files.newInputStream(path)) {
                byte[] buffer = new byte[16384];
                for (int count; (count = in.read(buffer)) >= 0;) hash.update(buffer, 0, count);
            }
            return HexFormat.of().formatHex(hash.digest());
        } catch (NoSuchAlgorithmException e) { throw new AssertionError(e); }
    }
}
