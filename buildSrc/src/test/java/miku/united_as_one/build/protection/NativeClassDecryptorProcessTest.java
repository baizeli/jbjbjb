package miku.united_as_one.build.protection;

import org.junit.jupiter.api.Test;
import java.nio.file.*;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.TimeUnit;
import javax.tools.ToolProvider;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import static org.junit.jupiter.api.Assertions.*;

class NativeClassDecryptorProcessTest {
    @Test void realLibraryAuthenticatesJavaRecordsInAnIsolatedJvm() throws Exception {
        Path root = Path.of(System.getProperty("protection.projectRoot")).toAbsolutePath();
        Path parent = root.resolve("build/protection/work");
        Path work = NativeBuildSupport.createWork(parent);
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        try {
            String id = UUID.randomUUID().toString().replace("-", "");
            Path header = NativeBuildSupport.writeHeader(work, key, id);
            Path library = NativeBuildSupport.buildHost(root, work, header, work.resolve("dist"));
            byte[] encoded;
            byte[] containerId = new byte[ContainerFormat.CONTAINER_ID_SIZE];
            new SecureRandom().nextBytes(containerId);
            try (var writer = new ProtectedContainerWriter(key, "genius_genesis", "2.0",
                    id, containerId, new SecureRandom())) {
                writer.add("sample/测试𠮷", 61, new byte[]{1,2,3,4,5,6,7});
                encoded = writer.finish();
            }
            byte[] payload = ProtectedContainerReader.read(encoded, "genius_genesis", "2.0", id)
                    .record("sample/测试𠮷").encodedPayload();
            ByteArrayOutputStream coverBytes = new ByteArrayOutputStream();
            ImageIO.write(new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB), "PNG", coverBytes);
            Map<String, byte[]> covers = new LinkedHashMap<>();
            for (int i = 0; i < 8; i++)
                covers.put("assets/genius_genesis/textures/misc/probe_" + i + ".png", coverBytes.toByteArray());
            var shards = ProtectedPngShardWriter.write(
                    encoded, "genius_genesis", "2.0", new SecureRandom(), covers);
            Path record = work.resolve("record.bin");
            Files.write(record, payload);
            Files.write(work.resolve("classes.idx"), shards.index());
            for (var shard : shards.shards().entrySet()) {
                Path target = work.resolve(shard.getKey());
                Files.createDirectories(target.getParent()); Files.write(target, shard.getValue());
            }
            Files.write(work.resolve("texture.bin"), BuildTextureRecordFormat.encrypt(
                    "assets/genius_genesis/textures/test.png", new byte[]{9,8,7}, key, writerNonce()));
            Path classes = Files.createDirectory(work.resolve("classes"));
            String javaPackage = "gradle/protection/src/main/java/miku/united_as_one/core/protection/";
            int compiled = ToolProvider.getSystemJavaCompiler().run(null, null, null,
                    "-proc:none", "--release", "17", "-encoding", "UTF-8", "-d", classes.toString(),
                    root.resolve(javaPackage + "NativeClassDecryptor.java").toString(),
                    root.resolve(javaPackage + "ProtectionProtocol.java").toString(),
                    root.resolve(javaPackage + "ProtectionException.java").toString(),
                     root.resolve(javaPackage + "ProtectionDecryptor.java").toString(),
                     root.resolve(javaPackage + "ProtectionBootstrapDescriptor.java").toString(),
                     root.resolve(javaPackage + "ProtectionManifest.java").toString(),
                    root.resolve(javaPackage + "ProtectionPlatform.java").toString(),
                    root.resolve(javaPackage + "ProtectedClassIndex.java").toString(),
                     root.resolve(javaPackage + "ProtectedPngShardReader.java").toString(),
                     root.resolve(javaPackage + "ProtectedGlslCarrierReader.java").toString(),
                     root.resolve(javaPackage + "ProtectedPngChunks.java").toString(),
                    root.resolve(javaPackage + "ProtectionResource.java").toString(),
                    root.resolve(javaPackage + "ProtectedTextureRecord.java").toString(),
                    root.resolve("gradle/scripts/tests/ProtectionNativeProbe.java").toString());
            assertEquals(0, compiled);
            Set<String> jdks = new LinkedHashSet<>();
            jdks.add(System.getProperty("java.home"));
            for (String variable : List.of("GENESIS_JAVA17_HOME", "GENESIS_JAVA21_HOME")) {
                String value = System.getenv(variable);
                if (value != null && !value.isBlank()) jdks.add(value);
            }
            for (String jdk : jdks) {
                String java = Path.of(jdk, "bin",
                        System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java").toString();
                Path log = work.resolve("probe.log");
                Process process = new ProcessBuilder(java, "-Xverify:all", "-cp", classes.toString(),
                        "ProtectionNativeProbe", library.toString(), record.toString(), id)
                        .redirectErrorStream(true).redirectOutput(log.toFile()).start();
                if (!process.waitFor(30, TimeUnit.SECONDS)) {
                    process.destroyForcibly().waitFor();
                    fail("JNI probe timed out");
                }
                assertEquals(0, process.exitValue(), Files.readString(log));
                assertTrue(Files.readString(log).contains("JNI_ROUNDTRIP_OK"));
                System.out.println(Files.readString(log).trim());
            }
        } finally {
            Arrays.fill(key, (byte) 0);
            NativeBuildSupport.cleanup(parent, work);
        }
    }

    private static byte[] writerNonce() {
        byte[] nonce = new byte[12];
        new SecureRandom().nextBytes(nonce);
        return nonce;
    }
}
