package miku.united_as_one.core.protection;

import org.junit.jupiter.api.Test;
import java.io.*;
import java.net.URLClassLoader;
import java.nio.file.*;
import java.util.List;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.util.zip.*;
import static org.junit.jupiter.api.Assertions.*;

class ProtectionResourceTest {
    @Test void opensOwnJarRelativeResourcesIncludingUnicodeNames() throws Exception {
        Path temporary = Files.createTempDirectory(Path.of(System.getProperty("java.io.tmpdir")), "genesis-resources-");
        Path jar = temporary.resolve("genius_genesis-resources.jar");
        String index = "data/genius_genesis/0123456789abcdef0123456789abcdef/0123456789abcdef01234567.bin";
        String inventory = "data/genius_genesis/1123456789abcdef0123456789abcdef/1123456789abcdef01234567.bin";
        String signature = "data/genius_genesis/2123456789abcdef0123456789abcdef/2123456789abcdef01234567.bin";
        var descriptor = new ProtectionBootstrapDescriptor.Descriptor(ProtectionProtocol.RESOURCE_LAYOUT_VERSION, 2, true, new byte[16],
                "genius_genesis", "2.0", index, inventory, signature, List.of(
                new ProtectionBootstrapDescriptor.NativeEntry(1, 1,
                        "miku/united_as_one/genesis/api/spell/eldritch/genesis_bootstrap.dll", new byte[32])));
        ByteArrayOutputStream plainPng = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB), "PNG", plainPng));
        byte[] bootstrap = ProtectedPngChunks.replace(plainPng.toByteArray(),
                java.util.Map.of(ProtectedPngChunks.BOOTSTRAP, ProtectionBootstrapDescriptor.encode(descriptor)));
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(jar))) {
            for (Class<?> type : List.of(ProtectionResource.class, ProtectionBootstrapDescriptor.class,
                    ProtectedPngChunks.class)) addClass(out, type);
            add(out, "META-INF/services/cpw.mods.modlauncher.api.ITransformationService",
                    "miku.united_as_one.core.GenesisTransformationService\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            add(out, ProtectionResource.BOOTSTRAP_PATH, bootstrap);
            add(out, index, new byte[]{2, 3});
            add(out, "assets/genius_genesis/textures/生命链接.png", new byte[]{4, 5});
        }
        try (URLClassLoader loader = new URLClassLoader(new java.net.URL[]{jar.toUri().toURL()}, ClassLoader.getPlatformClassLoader())) {
            Class<?> resources = Class.forName(ProtectionResource.class.getName(), true, loader);
            assertEquals(true, resources.getMethod("isProtectedArtifact").invoke(null));
            try (InputStream in = (InputStream) resources.getMethod("openClassIndex", String.class).invoke(null,
                    index)) {
                assertArrayEquals(new byte[]{2, 3}, in.readAllBytes());
            }
            try (InputStream in = (InputStream) resources.getMethod("open", String.class)
                    .invoke(null, "/assets/genius_genesis/textures/生命链接.png")) {
                assertArrayEquals(new byte[]{4, 5}, in.readAllBytes());
            }
        }
    }
    private static void addClass(ZipOutputStream out, Class<?> type) throws IOException {
        String path = type.getName().replace('.', '/') + ".class";
        try (InputStream bytes = type.getResourceAsStream("/" + path)) {
            assertNotNull(bytes, path);
            add(out, path, bytes.readAllBytes());
        }
        for (Class<?> nested : type.getDeclaredClasses()) addClass(out, nested);
    }
    private static void add(ZipOutputStream out, String name, byte[] value) throws IOException {
        out.putNextEntry(new ZipEntry(name)); out.write(value); out.closeEntry();
    }
}
