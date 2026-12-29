package miku.united_as_one.build.protection;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.util.CheckClassAdapter;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClassSkeletonizerTest {
    @Deprecated
    static final class SecretFixture implements Runnable {
        static final String SECRET = "unrecoverable-spell-formula";
        private int damage = 73;

        @Override
        public void run() {
            System.out.println(SECRET + damage);
        }

        int calculate(int level) {
            return level * damage + 19;
        }
    }

    @Test
    void preservesShapeButRemovesEveryImplementationConstant() throws Exception {
        byte[] original = classBytes(SecretFixture.class);
        byte[] skeleton = ClassSkeletonizer.skeletonize(original);
        ClassNode node = read(skeleton);

        assertEquals(61, node.version);
        assertTrue(node.interfaces.contains("java/lang/Runnable"));
        assertNotNull(node.visibleAnnotations);
        assertTrue(node.visibleAnnotations.stream().anyMatch(a -> "Ljava/lang/Deprecated;".equals(a.desc)));
        assertTrue(method(node, "calculate", "(I)I").instructions.size() > 0);
        assertFalse(new String(skeleton, StandardCharsets.ISO_8859_1)
                .contains("unrecoverable-spell-formula"));
        assertTrue(ClassLeakScanner.scan(original, skeleton).clean(),
                () -> ClassLeakScanner.scan(original, skeleton).findings().toString());

        StringWriter verifierOutput = new StringWriter();
        CheckClassAdapter.verify(new ClassReader(skeleton), false, new PrintWriter(verifierOutput));
        assertTrue(verifierOutput.toString().isBlank(), verifierOutput::toString);
    }

    @Test
    void scannerRejectsAnUnmodifiedClass() throws Exception {
        byte[] original = classBytes(SecretFixture.class);
        ClassLeakScanner.Result result = ClassLeakScanner.scan(original, original);
        assertFalse(result.clean());
        assertTrue(result.findings().stream().anyMatch(value -> value.contains("implementation")));
    }

    private static byte[] classBytes(Class<?> type) throws IOException {
        String path = "/" + type.getName().replace('.', '/') + ".class";
        try (InputStream in = type.getResourceAsStream(path)) {
            if (in == null) {
                throw new IOException("missing fixture " + path);
            }
            return in.readAllBytes();
        }
    }

    private static ClassNode read(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        return node;
    }

    private static MethodNode method(ClassNode node, String name, String descriptor) {
        return node.methods.stream()
                .filter(method -> name.equals(method.name) && descriptor.equals(method.desc))
                .findFirst()
                .orElseThrow();
    }
}
