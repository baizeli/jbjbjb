package miku.united_as_one.build.protection;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import java.io.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class ProtectionBuildPolicyTest {
    @Test void javaHudKeepsOnlyTheProtectionRuntime() {
        var root = java.nio.file.Path.of(System.getProperty("protection.projectRoot"));
        assertTrue(java.nio.file.Files.isRegularFile(root.resolve("gradle/protection/native/src/class_decryptor.cpp")));
        assertTrue(java.nio.file.Files.isRegularFile(root.resolve(
                "src/main/java/miku/united_as_one/genesis/client/spellhud/nativebridge/PureJavaSpellCardEngine.java")));
        assertFalse(java.nio.file.Files.exists(root.resolve("modules/native-ui")));
        assertFalse(java.nio.file.Files.exists(root.resolve("gradle/native-ui")));
    }
    public static class Helper {
        private static final String CONSTANT = "preserved-value";
        private static int secret(int value) { return value * 7; }
        public static int run() { java.util.function.IntUnaryOperator op = Helper::secret; return op.applyAsInt(6); }
    }
    @Test void chineseRemapperPreservesConstantsAndRemapsMethodHandles() throws Exception {
        String owner = Helper.class.getName().replace('.', '/');
        byte[] bytes;
        try (InputStream in = Helper.class.getResourceAsStream("/" + owner + ".class")) { bytes = in.readAllBytes(); }
        var remapper = new ChineseClassObfuscator(Set.of(owner));
        Map<String, byte[]> mapped = remapper.obfuscateAll(Map.of(owner, bytes));
        ClassNode node = new ClassNode(); new ClassReader(mapped.get(owner)).accept(node, 0);
        assertEquals(owner, node.name);
        assertTrue(node.fields.stream().anyMatch(f -> "preserved-value".equals(f.value)));
        assertTrue(remapper.mappings().containsKey(owner + "#Msecret(I)I"));
        ClassLoader isolated = new ClassLoader(getClass().getClassLoader()) {
            @Override protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                if (!name.equals(Helper.class.getName())) return super.loadClass(name, resolve);
                Class<?> found = findLoadedClass(name);
                if (found == null) found = defineClass(name, mapped.get(owner), 0, mapped.get(owner).length);
                if (resolve) resolveClass(found); return found;
            }
        };
        assertEquals(42, isolated.loadClass(Helper.class.getName()).getMethod("run").invoke(null));
    }
    @Test void textureAuthenticationBindsLogicalPathAndRejectsTampering() throws Exception {
        byte[] key = new byte[32]; Arrays.fill(key, (byte) 19);
        byte[] png = {(byte)137,80,78,71,13,10,26,10,1,2,3};
        String path = "assets/genius_genesis/textures/gui/spell_icons/生命链接.png";
        byte[] nonce = new byte[12]; Arrays.fill(nonce, (byte) 4);
        byte[] encrypted = BuildTextureRecordFormat.encrypt(path, png, key, nonce);
        assertArrayEquals(png, BuildTextureRecordFormat.decrypt(encrypted, path, key));
        assertThrows(SecurityException.class, () -> BuildTextureRecordFormat.decrypt(encrypted, path + "x", key));
        encrypted[encrypted.length - 1] ^= 1;
        assertThrows(javax.crypto.AEADBadTagException.class, () -> BuildTextureRecordFormat.decrypt(encrypted, path, key));
    }
    @Test void missingWindowsBuilderCannotBecomeARelease() {
        assertThrows(IOException.class, () -> NativeBuildSupport.requireBuilders(true, ""));
        assertThrows(IOException.class, () -> NativeBinary.validate(new byte[256], true, "a".repeat(32)));
        assertThrows(IOException.class, () -> NativeBinary.validate(new byte[256], false, "a".repeat(32)));
    }
}
