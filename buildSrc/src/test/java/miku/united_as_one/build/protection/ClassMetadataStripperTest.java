package miku.united_as_one.build.protection;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.*;

import static org.junit.jupiter.api.Assertions.*;

class ClassMetadataStripperTest {
    @Test void removesDebugNamesButKeepsExecutableClassShape() {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "sample/Helper", null, "java/lang/Object", null);
        writer.visitSource("SecretSource.java", "SMAP secret");
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC,
                "calculate", "(I)I", null, null);
        method.visitParameter("valuableParameter", 0);
        method.visitCode(); Label start = new Label(), end = new Label();
        method.visitLabel(start); method.visitLineNumber(123, start);
        method.visitVarInsn(Opcodes.ILOAD, 0); method.visitInsn(Opcodes.IRETURN);
        method.visitLabel(end); method.visitLocalVariable("valuableParameter", "I", null, start, end, 0);
        method.visitMaxs(1, 1); method.visitEnd(); writer.visitEnd();

        byte[] stripped = ClassMetadataStripper.strip(writer.toByteArray());
        String constants = new String(stripped, java.nio.charset.StandardCharsets.ISO_8859_1);
        assertFalse(constants.contains("SecretSource"));
        assertFalse(constants.contains("valuableParameter"));
        ClassReader reader = new ClassReader(stripped);
        assertEquals("sample/Helper", reader.getClassName());
        assertEquals(Opcodes.V17, reader.readShort(6));
    }
}
