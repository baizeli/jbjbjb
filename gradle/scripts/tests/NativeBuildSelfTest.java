import miku.united_as_one.core.protection.NativeClassDecryptor;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/** Build-host check against the newly compiled shared library; no secret key argument. */
public final class NativeBuildSelfTest {
    public static void main(String[] args) throws Exception {
        if (args.length != 3) throw new IllegalArgumentException("library challenge receipt");
        Path library = Path.of(args[0]).toAbsolutePath();
        Properties p = new Properties();
        try (var input = Files.newInputStream(Path.of(args[1]))) { p.load(input); }
        System.load(library.toString());
        if (NativeClassDecryptor.protocolVersion() != 2 || !NativeClassDecryptor.buildId().equals(p.getProperty("buildId")))
            throw new AssertionError("Native protocol/build ID mismatch");
        byte[] aad = HexFormat.of().parseHex(p.getProperty("aad"));
        byte[] payload = HexFormat.of().parseHex(p.getProperty("payload"));
        byte[] plain = NativeClassDecryptor.decrypt(aad, payload);
        try {
            if (!hash(plain).equals(p.getProperty("plaintextSha256"))) throw new AssertionError("Native embedded key mismatch");
        } finally { Arrays.fill(plain, (byte) 0); }
        payload[payload.length - 1] ^= 1;
        try { NativeClassDecryptor.decrypt(aad, payload); throw new AssertionError("Native accepted tampering"); }
        catch (SecurityException expected) { }
        Properties receipt = new Properties();
        receipt.setProperty("jniSelfTest", "PASS");
        receipt.setProperty("protocol", "2");
        receipt.setProperty("buildId", NativeClassDecryptor.buildId());
        receipt.setProperty("nativeSha256", hash(Files.readAllBytes(library)));
        receipt.setProperty("javaVersion", System.getProperty("java.version"));
        try (var out = Files.newOutputStream(Path.of(args[2]))) { receipt.store(out, "Actual JNI library self-test"); }
        System.out.println("JNI_BUILD_SELF_TEST_PASS");
    }
    private static String hash(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
}
