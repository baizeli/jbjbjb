package miku.united_as_one.build.protection;

import org.objectweb.asm.*;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.*;
import java.util.*;

/** Conservative opt-in member obfuscation. Class names and framework entry points remain stable. */
public final class ChineseClassObfuscator {
    private final Set<String> selected;
    private final Map<String, String> mappings = new LinkedHashMap<>();
    public ChineseClassObfuscator(Collection<String> selectedClasses) { selected = Set.copyOf(selectedClasses); }

    public Map<String, byte[]> obfuscateAll(Map<String, byte[]> input) {
        if (!input.keySet().containsAll(selected)) throw new IllegalArgumentException("obfuscation class is not protected");
        mappings.clear();
        Set<String> literalNames = new HashSet<>();
        Map<String, ClassNode> nodes = new TreeMap<>();
        input.forEach((name, bytes) -> {
            ClassNode node = new ClassNode(); new ClassReader(bytes).accept(node, 0); nodes.put(name, node);
            for (MethodNode method : node.methods) for (AbstractInsnNode insn : method.instructions)
                if (insn instanceof LdcInsnNode ldc && ldc.cst instanceof String value) literalNames.add(value);
        });
        ChineseObfuscationDictionary dictionary = new ChineseObfuscationDictionary();
        for (String owner : new TreeSet<>(selected)) {
            ClassNode node = nodes.get(owner);
            if (owner.contains("/mixin/") || node.visibleAnnotations != null || node.invisibleAnnotations != null
                    || (node.access & (Opcodes.ACC_ENUM | Opcodes.ACC_RECORD | Opcodes.ACC_ANNOTATION)) != 0)
                throw new IllegalArgumentException("obfuscation requires an unannotated non-Mixin helper: " + owner);
            Set<String> occupied = new HashSet<>();
            node.fields.forEach(field -> occupied.add(field.name));
            node.methods.forEach(method -> occupied.add(method.name));
            for (FieldNode field : node.fields) {
                if ((field.access & (Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC)) != (Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC)
                        || field.visibleAnnotations != null || field.invisibleAnnotations != null
                        || literalNames.contains(field.name) || field.name.equals("serialVersionUID")) continue;
                mappings.put(owner + "#F" + field.name + field.desc, next(dictionary, occupied));
            }
            for (MethodNode method : node.methods) {
                if ((method.access & (Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC)) != (Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC)
                        || (method.access & (Opcodes.ACC_NATIVE | Opcodes.ACC_ABSTRACT)) != 0 || method.name.startsWith("<")
                        || method.visibleAnnotations != null || method.invisibleAnnotations != null
                        || literalNames.contains(method.name)) continue;
                mappings.put(owner + "#M" + method.name + method.desc, next(dictionary, occupied));
            }
        }
        Remapper remapper = new Remapper() {
            @Override public String mapFieldName(String owner, String name, String descriptor) {
                return mappings.getOrDefault(owner + "#F" + name + descriptor, name);
            }
            @Override public String mapMethodName(String owner, String name, String descriptor) {
                return mappings.getOrDefault(owner + "#M" + name + descriptor, name);
            }
        };
        Map<String, byte[]> output = new LinkedHashMap<>();
        input.forEach((name, bytes) -> {
            ClassWriter writer = new ClassWriter(0);
            // Remap all nestmate calls and invokedynamic handles, not just declarations.
            new ClassReader(bytes).accept(new ClassRemapper(writer, remapper), ClassReader.SKIP_DEBUG);
            output.put(name, writer.toByteArray());
        });
        return output;
    }
    private static String next(ChineseObfuscationDictionary dictionary, Set<String> occupied) {
        String name; do { name = dictionary.next(""); } while (!occupied.add(name)); return name;
    }
    public Map<String, String> mappings() { return Map.copyOf(mappings); }
}
