package miku.united_as_one.build.protection;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.util.Objects;

/** Replaces executable code with verifier-safe fail-closed bodies while preserving class shape. */
public final class ClassSkeletonizer {
    public static final String PLACEHOLDER_MESSAGE = "protected class was not transformed";

    private ClassSkeletonizer() {
    }

    public static byte[] skeletonize(byte[] original) {
        Objects.requireNonNull(original, "original");
        ClassNode node = new ClassNode(Opcodes.ASM9);
        new ClassReader(original).accept(node, 0);
        if (node.version != ContainerFormat.CLASS_VERSION) {
            throw new IllegalArgumentException("only Java 17 class files can be protected: " + node.name);
        }

        node.sourceFile = null;
        node.sourceDebug = null;
        node.attrs = null;
        if (node.recordComponents != null) {
            node.recordComponents.forEach(component -> component.attrs = null);
        }
        for (FieldNode field : node.fields) {
            field.value = null;
            field.attrs = null;
        }
        for (MethodNode method : node.methods) {
            stripImplementation(method);
        }

        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static void stripImplementation(MethodNode method) {
        method.instructions.clear();
        method.tryCatchBlocks.clear();
        method.localVariables = null;
        method.visibleLocalVariableAnnotations = null;
        method.invisibleLocalVariableAnnotations = null;
        method.parameters = null;
        method.attrs = null;
        method.maxLocals = 0;
        method.maxStack = 0;

        if ((method.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0) {
            return;
        }
        method.instructions.add(new TypeInsnNode(Opcodes.NEW, "java/lang/LinkageError"));
        method.instructions.add(new InsnNode(Opcodes.DUP));
        method.instructions.add(new LdcInsnNode(PLACEHOLDER_MESSAGE));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/LinkageError", "<init>",
                "(Ljava/lang/String;)V", false));
        method.instructions.add(new InsnNode(Opcodes.ATHROW));
    }
}
