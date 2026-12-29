package miku.united_as_one.build.protection;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Disposable per-build key input. Never place this directory in a build cache or publish it. */
public final class NativeBuildSupport {
    private NativeBuildSupport() {}
    public static Path createWork(Path parent) throws IOException {
        Files.createDirectories(parent);
        Path work = Files.createTempDirectory(parent, "native-");
        if (Files.getFileStore(work).supportsFileAttributeView("posix"))
            Files.setPosixFilePermissions(work, PosixFilePermissions.fromString("rwx------"));
        return work;
    }
    public static Path writeHeader(Path work, byte[] key, String buildId) throws IOException {
        ContainerFormat.validateKey(key);
        if (!buildId.matches("[0-9a-f]{32}")) throw new IllegalArgumentException("invalid build identifier");
        SecureRandom random = new SecureRandom();
        ByteBuffer bytes = ByteBuffer.wrap(key).order(ByteOrder.LITTLE_ENDIAN);
        StringJoiner fragments = new StringJoiner(", ");
        StringJoiner masks = new StringJoiner(", ");
        for (int i = 0; i < 4; i++) {
            long mask = random.nextLong();
            masks.add("0x" + Long.toUnsignedString(mask, 16) + "ULL");
            fragments.add("0x" + Long.toUnsignedString(bytes.getLong() ^ mask, 16) + "ULL");
        }
        Path header = work.resolve("key.hpp");
        Files.writeString(header, "#pragma once\n#include <cstdint>\n"
                + "static const volatile std::uint64_t GENESIS_KEY_FRAGMENTS[4] = {" + fragments + "};\n"
                + "static const volatile std::uint64_t GENESIS_KEY_MASKS[4] = {" + masks + "};\n"
                + "#define GENESIS_BUILD_ID \"" + buildId + "\"\n", StandardCharsets.UTF_8,
                StandardOpenOption.CREATE_NEW);
        // Public test vector, not key material. Both builders must load the actual library
        // and decrypt it, proving that its protocol, build identity and embedded key match.
        try {
            byte[] aad = ("genesis.native.selftest:" + buildId).getBytes(StandardCharsets.UTF_8);
            byte[] plain = new byte[32]; random.nextBytes(plain);
            var cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, new javax.crypto.spec.SecretKeySpec(key, "AES"),
                    new javax.crypto.spec.GCMParameterSpec(128, new byte[12]));
            cipher.updateAAD(aad);
            byte[] encrypted = cipher.doFinal(plain);
            byte[] payload = ByteBuffer.allocate(16 + encrypted.length).put(new byte[12]).putInt(encrypted.length)
                    .put(encrypted).array();
            Properties challenge = new Properties();
            challenge.setProperty("buildId", buildId);
            challenge.setProperty("aad", HexFormat.of().formatHex(aad));
            challenge.setProperty("payload", HexFormat.of().formatHex(payload));
            challenge.setProperty("plaintextSha256", NativeBinary.hash(plain));
            try (var out = Files.newOutputStream(work.resolve("selftest.properties"), StandardOpenOption.CREATE_NEW)) {
                challenge.store(out, "Public per-build JNI challenge; contains no key");
            } finally { Arrays.fill(plain, (byte) 0); }
        } catch (java.security.GeneralSecurityException e) { throw new IOException("cannot create JNI challenge", e); }
        return header;
    }
    public static Path buildHost(Path root, Path work, Path header, Path output) throws Exception {
        boolean windows = System.getProperty("os.name").startsWith("Windows");
        List<String> command = List.of("powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File",
                    root.resolve("gradle/scripts/build-protection-windows.ps1").toString(),
                    "-KeyHeader", header.toString(), "-WorkDirectory", work.resolve("cmake").toString(),
                    "-OutputDirectory", output.toString());
        Files.createDirectories(output);
        Path log = work.resolve("native-build.log");
        Process process = new ProcessBuilder(command).directory(root.toFile()).redirectErrorStream(true)
                .redirectOutput(log.toFile()).start();
        if (!process.waitFor(10, TimeUnit.MINUTES)) {
            process.descendants().forEach(ProcessHandle::destroyForcibly);
            process.destroyForcibly();
            process.waitFor();
            throw new IOException("Native build timed out");
        }
        if (process.exitValue() != 0)
            throw new IOException("Native build failed:\n" + Files.readString(log));
        Path library = output.resolve("genesis_bootstrap.dll");
        if (!Files.isRegularFile(library)) throw new IOException("Windows Native output missing");
        validateReceipt(library, header.getParent().resolve("selftest.properties"), true);
        return library;
    }

    public static void requireBuilders(boolean release, String windowsBuilder) throws IOException {
        String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        String arch = System.getProperty("os.arch");
        if (!os.startsWith("windows") || !(arch.equals("amd64") || arch.equals("x86_64")))
            throw new IOException("Native protection requires a Windows x86-64 build host");
        if (!release) return;
        if (windowsBuilder == null || windowsBuilder.isBlank() || !Files.isRegularFile(Path.of(windowsBuilder)))
            throw new IOException("Windows Native builder script is missing");
    }

    public static Path buildFor(Path root, Path work, Path header, String bridge) throws Exception {
        boolean windows = true;
        Path out = work.resolve(windows ? "windows/dist" : "linux/dist");
        boolean hostWindows = System.getProperty("os.name").startsWith("Windows");
        if (windows == hostWindows && (bridge == null || bridge.isBlank()))
            return buildHost(root, work.resolve(windows ? "windows" : "linux"), header, out);
        if (bridge == null || bridge.isBlank()) throw new IOException("missing Native platform builder");
        Path script = Path.of(bridge).toAbsolutePath();
        if (!Files.isRegularFile(script)) throw new IOException("Native builder is not a file");
        Files.createDirectories(out);
        Path cmake = work.resolve(windows ? "windows/cmake" : "linux/cmake");
        List<String> args = hostWindows ? List.of("powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass",
                "-File", script.toString(), "-KeyHeader", header.toString(), "-WorkDirectory", cmake.toString(),
                "-OutputDirectory", out.toString()) : List.of("bash", script.toString(), header.toString(), cmake.toString(), out.toString());
        Path log = out.resolve("builder.log");
        Process process = new ProcessBuilder(args).directory(root.toFile()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        if (!process.waitFor(10, TimeUnit.MINUTES)) {
            process.descendants().forEach(ProcessHandle::destroyForcibly);
            process.destroyForcibly().waitFor();
            throw new IOException("cross-platform Native build timed out");
        }
        if (process.exitValue() != 0) throw new IOException("cross-platform Native build failed:\n"
                + new String(Files.readAllBytes(log), StandardCharsets.UTF_8));
        Path library = out.resolve(windows ? "genesis_bootstrap.dll" : "libgenesis_bootstrap.so");
        validateReceipt(library, header.getParent().resolve("selftest.properties"), windows);
        return library;
    }

    private static void validateReceipt(Path library, Path challenge, boolean windows) throws IOException {
        Properties expected = new Properties(), receipt = new Properties();
        try (var in = Files.newInputStream(challenge)) { expected.load(in); }
        try (var in = Files.newInputStream(library.getParent().resolve("verification.properties"))) { receipt.load(in); }
        byte[] bytes = Files.readAllBytes(library);
        NativeBinary.validate(bytes, windows, expected.getProperty("buildId"));
        if (!"PASS".equals(receipt.getProperty("jniSelfTest"))
                || !Integer.toString(ContainerFormat.VERSION).equals(receipt.getProperty("protocol"))
                || !expected.getProperty("buildId").equals(receipt.getProperty("buildId"))
                || !NativeBinary.hash(bytes).equals(receipt.getProperty("nativeSha256")))
            throw new IOException("Native builder receipt does not match the actual library");
    }
    /** Restricted to our generated native-* directory and never follows directory symlinks. */
    public static void cleanup(Path parent, Path work) throws IOException {
        Path base = parent.toRealPath();
        Path actual = work.toRealPath();
        if (!actual.getParent().equals(base) || !actual.getFileName().toString().startsWith("native-"))
            throw new IOException("refusing cleanup outside the generated Native work directory");
        try (var paths = Files.walk(actual)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.delete(path);
        }
    }
}
