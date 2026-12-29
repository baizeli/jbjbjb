package miku.united_as_one.build.protection;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ConstantDynamic;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.LineNumberNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Static release gate that rejects executable/debug information left in skeleton classes. */
public final class ClassLeakScanner {
    private ClassLeakScanner() {
    }

    public static Result scan(byte[] original, byte[] skeleton) {
        Objects.requireNonNull(original, "original");
        Objects.requireNonNull(skeleton, "skeleton");
        List<String> findings = new ArrayList<>();
        ClassNode source = read(original, findings, "original");
        ClassNode reduced = read(skeleton, findings, "skeleton");
        if (source == null || reduced == null) {
            return new Result(findings);
        }

        compareClassShape(source, reduced, findings);
        inspectSkeletonBodies(reduced, findings);
        inspectConstantLeakage(original, source, skeleton, findings);
        return new Result(findings);
    }

    private static ClassNode read(byte[] bytes, List<String> findings, String label) {
        try {
            ClassNode node = new ClassNode(Opcodes.ASM9);
            new ClassReader(bytes).accept(node, 0);
            return node;
        } catch (RuntimeException e) {
            findings.add(label + " class is not readable: " + e.getMessage());
            return null;
        }
    }

    private static void compareClassShape(ClassNode source, ClassNode reduced, List<String> findings) {
        if (source.version != reduced.version || source.access != reduced.access
                || !Objects.equals(source.name, reduced.name)
                || !Objects.equals(source.signature, reduced.signature)
                || !Objects.equals(source.superName, reduced.superName)
                || !source.interfaces.equals(reduced.interfaces)) {
            findings.add("class declaration changed");
        }

        Map<String, String> sourceFields = new HashMap<>();
        Map<String, String> reducedFields = new HashMap<>();
        for (FieldNode field : source.fields) {
            sourceFields.put(field.name + field.desc, field.access + ":" + field.signature);
        }
        for (FieldNode field : reduced.fields) {
            reducedFields.put(field.name + field.desc, field.access + ":" + field.signature);
            if (field.value != null) {
                findings.add("field constant remains: " + field.name);
            }
        }
        if (!sourceFields.equals(reducedFields)) {
            findings.add("field declarations changed");
        }

        Map<String, String> sourceMethods = methodShape(source.methods);
        Map<String, String> reducedMethods = methodShape(reduced.methods);
        if (!sourceMethods.equals(reducedMethods)) {
            findings.add("method declarations changed");
        }
    }

    private static Map<String, String> methodShape(List<MethodNode> methods) {
        Map<String, String> result = new HashMap<>();
        for (MethodNode method : methods) {
            result.put(method.name + method.desc,
                    method.access + ":" + method.signature + ":" + String.join(",", method.exceptions));
        }
        return result;
    }

    private static void inspectSkeletonBodies(ClassNode reduced, List<String> findings) {
        if (reduced.sourceFile != null || reduced.sourceDebug != null) {
            findings.add("source/debug attribute remains");
        }
        for (MethodNode method : reduced.methods) {
            if (method.localVariables != null && !method.localVariables.isEmpty()) {
                findings.add("local variables remain in " + method.name + method.desc);
            }
            for (AbstractInsnNode instruction : method.instructions) {
                if (instruction instanceof LineNumberNode || instruction instanceof FrameNode) {
                    findings.add("line/frame metadata remains in " + method.name + method.desc);
                    break;
                }
            }
            boolean bodyless = (method.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0;
            if (bodyless) {
                if (realInstructions(method).size() != 0) {
                    findings.add("abstract/native method has a body: " + method.name + method.desc);
                }
            } else if (!isPlaceholder(method)) {
                findings.add("non-placeholder implementation remains: " + method.name + method.desc);
            }
        }
    }

    private static boolean isPlaceholder(MethodNode method) {
        List<AbstractInsnNode> instructions = realInstructions(method);
        if (instructions.size() != 5) {
            return false;
        }
        if (!(instructions.get(0) instanceof TypeInsnNode creation)
                || creation.getOpcode() != Opcodes.NEW
                || !"java/lang/LinkageError".equals(creation.desc)
                || instructions.get(1).getOpcode() != Opcodes.DUP
                || !(instructions.get(2) instanceof LdcInsnNode message)
                || !ClassSkeletonizer.PLACEHOLDER_MESSAGE.equals(message.cst)
                || !(instructions.get(3) instanceof MethodInsnNode constructor)
                || constructor.getOpcode() != Opcodes.INVOKESPECIAL
                || !"java/lang/LinkageError".equals(constructor.owner)
                || !"<init>".equals(constructor.name)
                || !"(Ljava/lang/String;)V".equals(constructor.desc)) {
            return false;
        }
        return instructions.get(4).getOpcode() == Opcodes.ATHROW;
    }

    private static List<AbstractInsnNode> realInstructions(MethodNode method) {
        List<AbstractInsnNode> result = new ArrayList<>();
        for (AbstractInsnNode instruction : method.instructions) {
            if (instruction.getOpcode() >= 0) {
                result.add(instruction);
            }
        }
        return result;
    }

    private static void inspectConstantLeakage(byte[] original, ClassNode source, byte[] skeleton, List<String> findings) {
        Set<String> implementationStrings = new HashSet<>();
        for (FieldNode field : source.fields) {
            collectValue(field.value, implementationStrings);
        }
        for (MethodNode method : source.methods) {
            for (AbstractInsnNode instruction : method.instructions) {
                if (instruction instanceof LdcInsnNode ldc) {
                    collectValue(ldc.cst, implementationStrings);
                } else if (instruction instanceof InvokeDynamicInsnNode dynamic) {
                    for (Object argument : dynamic.bsmArgs) {
                        collectValue(argument, implementationStrings);
                    }
                }
            }
        }

        Set<String> allowedMetadata = new HashSet<>();
        try {
            // Legitimate annotation defaults, type/parameter annotations and member names may
            // coincide with implementation strings or local variable names.
            allowedMetadata.addAll(utf8Constants(ClassSkeletonizer.skeletonize(original)));
        } catch (IOException e) {
            findings.add("cannot inspect required class metadata");
            return;
        }
        collectAnnotations(source.visibleAnnotations, allowedMetadata);
        collectAnnotations(source.invisibleAnnotations, allowedMetadata);
        source.fields.forEach(field -> {
            collectAnnotations(field.visibleAnnotations, allowedMetadata);
            collectAnnotations(field.invisibleAnnotations, allowedMetadata);
        });
        source.methods.forEach(method -> {
            collectAnnotations(method.visibleAnnotations, allowedMetadata);
            collectAnnotations(method.invisibleAnnotations, allowedMetadata);
        });
        implementationStrings.removeAll(allowedMetadata);
        implementationStrings.remove(ClassSkeletonizer.PLACEHOLDER_MESSAGE);

        Set<String> skeletonConstants;
        try {
            skeletonConstants = utf8Constants(skeleton);
        } catch (IOException e) {
            findings.add("cannot inspect skeleton constant pool: " + e.getMessage());
            return;
        }
        for (String secret : implementationStrings) {
            if (!secret.isEmpty() && skeletonConstants.contains(secret)) {
                findings.add("implementation string remains: " + secret);
            }
        }
        if (source.sourceFile != null && skeletonConstants.contains(source.sourceFile)
                && !allowedMetadata.contains(source.sourceFile)) {
            findings.add("source file name remains: " + source.sourceFile);
        }
        for (MethodNode method : source.methods) {
            if (method.localVariables == null) {
                continue;
            }
            method.localVariables.forEach(local -> {
                if (!"this".equals(local.name) && skeletonConstants.contains(local.name)
                        && !allowedMetadata.contains(local.name)) {
                    findings.add("local variable name remains: " + local.name);
                }
            });
        }
    }

    private static void collectAnnotations(List<AnnotationNode> annotations, Set<String> strings) {
        if (annotations == null) {
            return;
        }
        for (AnnotationNode annotation : annotations) {
            collectValue(annotation.values, strings);
        }
    }

    private static void collectValue(Object value, Set<String> strings) {
        if (value instanceof String string) {
            strings.add(string);
        } else if (value instanceof ConstantDynamic dynamic) {
            for (int index = 0; index < dynamic.getBootstrapMethodArgumentCount(); index++) {
                collectValue(dynamic.getBootstrapMethodArgument(index), strings);
            }
        } else if (value instanceof Collection<?> collection) {
            collection.forEach(item -> collectValue(item, strings));
        } else if (value instanceof Object[] array) {
            for (Object item : array) {
                collectValue(item, strings);
            }
        }
    }

    private static Set<String> utf8Constants(byte[] classBytes) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(classBytes));
        if (in.readInt() != 0xCAFEBABE) {
            throw new IOException("invalid class magic");
        }
        in.readUnsignedShort();
        in.readUnsignedShort();
        int count = in.readUnsignedShort();
        Set<String> values = new HashSet<>();
        for (int index = 1; index < count; index++) {
            int tag = in.readUnsignedByte();
            switch (tag) {
                case 1 -> values.add(in.readUTF());
                case 3, 4 -> in.skipNBytes(4);
                case 5, 6 -> {
                    in.skipNBytes(8);
                    index++;
                }
                case 7, 8, 16, 19, 20 -> in.skipNBytes(2);
                case 9, 10, 11, 12, 17, 18 -> in.skipNBytes(4);
                case 15 -> in.skipNBytes(3);
                default -> throw new IOException("unknown constant-pool tag " + tag);
            }
        }
        return values;
    }

    public record Result(List<String> findings) {
        public Result {
            findings = List.copyOf(findings);
        }

        public boolean clean() {
            return findings.isEmpty();
        }
    }
}
