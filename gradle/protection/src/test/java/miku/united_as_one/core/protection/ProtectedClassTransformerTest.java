package miku.united_as_one.core.protection;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class ProtectedClassTransformerTest {
    private byte[] fixture(String name) {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(61, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        var method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "value", "()I", null, null);
        method.visitCode(); method.visitIntInsn(Opcodes.BIPUSH, 42); method.visitInsn(Opcodes.IRETURN);
        method.visitMaxs(0,0); method.visitEnd(); writer.visitEnd(); return writer.toByteArray();
    }
    @Test void restoresImplementationAndZerosTemporaryBytes() {
        byte[] original = fixture("sample/Secret"); ClassNode node = new ClassNode(); new ClassReader(original).accept(node, 0);
        var transformer = new ProtectedClassTransformer(Set.of("sample/Secret"), name -> original);
        ClassNode restored = transformer.transform(node, null);
        assertEquals(42, ((IntInsnNode)restored.methods.get(0).instructions.getFirst()).operand);
        assertArrayEquals(new byte[original.length], original);
        assertEquals(1, transformer.targets().size());
    }
    @Test void failsClosedOnWrongClassShapeOrAuthenticationError() {
        ClassNode node = new ClassNode(); new ClassReader(fixture("sample/Secret")).accept(node, 0);
        assertThrows(ProtectionException.class, () -> new ProtectedClassTransformer(Set.of("sample/Secret"),
                name -> fixture("sample/Other")).transform(node, null));
        assertThrows(ProtectionException.class, () -> new ProtectedClassTransformer(Set.of("sample/Secret"),
                name -> { throw new SecurityException("tag"); }).transform(node, null));
    }
    @Test void restoresFromModLauncherSyntheticMissingClassNode() {
        byte[] original = fixture("sample/Secret");
        ClassNode missing = new ClassNode();
        missing.version = Opcodes.V1_8;
        missing.name = "sample/Secret";
        missing.superName = "java/lang/Object";
        ClassNode restored = new ProtectedClassTransformer(Set.of("sample/Secret"), name -> original)
                .transform(missing, null);
        assertEquals(Opcodes.V17, restored.version);
        assertEquals("sample/Secret", restored.name);
    }
}
