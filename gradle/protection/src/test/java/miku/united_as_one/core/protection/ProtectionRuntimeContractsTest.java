package miku.united_as_one.core.protection;

import org.junit.jupiter.api.Test;
import java.io.*;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import static org.junit.jupiter.api.Assertions.*;

class ProtectionRuntimeContractsTest {
    @Test void carrierReadersAreLinkedBeforeTheTransformerCanRun() throws Exception {
        String classFile = "/" + ProtectionRuntime.class.getName().replace('.', '/') + ".class";
        ClassNode node = new ClassNode();
        try (InputStream input = ProtectionRuntime.class.getResourceAsStream(classFile)) {
            assertNotNull(input);
            new ClassReader(input).accept(node, 0);
        }
        var method = node.methods.stream().filter(candidate -> candidate.name.equals("classTransformer"))
                .findFirst().orElseThrow();
        int png = -1, glsl = -1, texture = -1, transformer = -1, index = 0;
        for (var instruction : method.instructions) {
            if (instruction instanceof MethodInsnNode call) {
                if (call.owner.endsWith("/ProtectedPngShardReader") && call.name.equals("ensureLinked")) png = index;
                if (call.owner.endsWith("/ProtectedGlslCarrierReader") && call.name.equals("ensureLinked")) glsl = index;
                if (call.owner.endsWith("/ProtectedTextureRecord") && call.name.equals("ensureLinked")) texture = index;
                if (call.owner.endsWith("/ProtectedClassTransformer") && call.name.equals("<init>")) transformer = index;
            }
            index++;
        }
        assertTrue(png >= 0 && glsl >= 0 && texture >= 0
                        && transformer > png && transformer > glsl && transformer > texture,
                "every carrier parser must link before the transformer becomes reachable");
    }

    @Test void serviceLayerTextureDecoderDoesNotLinkBackToGameLayerBridge() throws Exception {
        String classFile = "/" + ProtectionRuntime.class.getName().replace('.', '/') + ".class";
        try (InputStream input = ProtectionRuntime.class.getResourceAsStream(classFile)) {
            assertNotNull(input);
            String constants = new String(input.readAllBytes(), StandardCharsets.ISO_8859_1);
            assertFalse(constants.contains("NativeTextureResources"));
            assertFalse(constants.contains("ProtectedTextureDecoder"));
        }
    }
    @Test void platformDetectionDoesNotConfuseDarwinWithWindows() {
        assertEquals(ProtectionPlatform.WINDOWS_X86_64, ProtectionPlatform.detect("Windows 11", "amd64"));
        assertThrows(UnsupportedOperationException.class, () -> ProtectionPlatform.detect("Linux", "x86_64"));
        assertEquals("/miku/united_as_one/genesis/api/spell/eldritch/genesis_bootstrap.dll",
                ProtectionPlatform.WINDOWS_X86_64.resource());
        assertThrows(RuntimeException.class, () -> ProtectionPlatform.detect("Darwin", "x86_64"));
        assertThrows(RuntimeException.class, () -> ProtectionPlatform.detect("Windows 11", "aarch64"));
    }
    @Test void releaseRequiresBothLibrariesAndCorrectEditionAssets() throws Exception {
        byte[] id = new byte[16], hash = new byte[32];
        var windows = new ProtectionBootstrapDescriptor.NativeEntry(1, 1,
                "miku/united_as_one/genesis/api/spell/eldritch/genesis_bootstrap.dll", hash);
        assertThrows(IllegalArgumentException.class, () -> new ProtectionBootstrapDescriptor.NativeEntry(1, 2,
                "miku/united_as_one/genesis/api/spell/eldritch/libgenesis_bootstrap.so", hash));
        var core = new ProtectionBootstrapDescriptor.NativeEntry(2, 1,
                "miku/united_as_one/genesis/api/spell/eldritch/genesis_core.dll", hash);
        assertFalse(ProtectionManifest.load(descriptor(id, java.util.List.of(windows, core))).probe());
        assertThrows(IOException.class, () -> ProtectionManifest.load(new ProtectionBootstrapDescriptor.Descriptor(
                ProtectionProtocol.RESOURCE_LAYOUT_VERSION, 2, false, id, "genius_genesis", "2.0", "data/genius_genesis/aa/01.bin",
                "data/genius_genesis/bb/02.bin", "data/genius_genesis/cc/03.bin", java.util.List.of(windows, core))));
    }
    @Test void plainResourceOverridesStayUntouchedAndInvalidMarkersClose() throws Exception {
        ByteArrayOutputStream encoded = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB), "PNG", encoded));
        byte[] png = encoded.toByteArray();
        try (InputStream resource = NativeTextureResources.open(new ByteArrayInputStream(png))) {
            assertArrayEquals(png, resource.readAllBytes());
        }
        assertThrows(IOException.class, () -> NativeTextureResources.validatePath("assets/genius_genesis/textures/../secret.png"));
        byte[] carrier = ProtectedPngChunks.replace(png,
                java.util.Map.of(ProtectedPngChunks.TEXTURE_DATA,
                        textureRecord("assets/genius_genesis/textures/test.png")));
        assertThrows(IOException.class, () -> NativeTextureResources.open(new ByteArrayInputStream(carrier)));
    }
    private ProtectionBootstrapDescriptor.Descriptor descriptor(byte[] id,
            java.util.List<ProtectionBootstrapDescriptor.NativeEntry> natives) {
        return new ProtectionBootstrapDescriptor.Descriptor(ProtectionProtocol.RESOURCE_LAYOUT_VERSION, 1, false, id, "genius_genesis", "2.0",
                "data/genius_genesis/aa/01.bin", "data/genius_genesis/bb/02.bin",
                "data/genius_genesis/cc/03.bin", natives);
    }
    private static byte[] textureRecord(String path) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            byte[] name = path.getBytes(StandardCharsets.UTF_8);
            out.writeInt(0x47475458); out.writeShort(2); out.writeShort(0);
            out.writeShort(name.length); out.write(name); out.write(new byte[12]);
            out.writeInt(16); out.write(new byte[16]);
        }
        return bytes.toByteArray();
    }
    @Test void archiveTextureNamesAllowUnicodeButRejectTraversalAndUrlSyntax() throws Exception {
        NativeTextureResources.validatePath("assets/genius_genesis/textures/gui/spell_icons/生命链接.png");
        for (String name : new String[]{"../secret", "a//b", "a\\b", "a#b", "a?b", "%2e%2e/secret", "a\u0000b"}) {
            assertThrows(IOException.class, () -> NativeTextureResources.validatePath(
                    "assets/genius_genesis/textures/" + name + ".png"));
        }
    }
}
