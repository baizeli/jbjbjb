package miku.united_as_one.core.protection;

import cpw.mods.modlauncher.api.*;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;
import java.util.*;
import java.util.stream.Collectors;

/** Replaces a metadata-only skeleton with authenticated bytes supplied by the runtime. */
public final class ProtectedClassTransformer implements ITransformer<ClassNode> {
    @FunctionalInterface public interface Decryptor { byte[] decrypt(String internalName) throws Exception; }
    private final Set<String> internalTargets;
    private final Decryptor decryptor;

    public ProtectedClassTransformer(Set<String> internalTargets, Decryptor decryptor) {
        this.internalTargets = Set.copyOf(internalTargets);
        this.internalTargets.forEach(ProtectionProtocol::validateInternalName);
        this.decryptor = Objects.requireNonNull(decryptor, "decryptor");
    }

    @Override public ClassNode transform(ClassNode skeleton, ITransformerVotingContext context) {
        if (!internalTargets.contains(skeleton.name)) return skeleton;
        byte[] bytes = null;
        try {
            bytes = decryptor.decrypt(skeleton.name);
            if (bytes == null || bytes.length < 8) throw new ProtectionException("empty decrypted class: " + skeleton.name);
            ClassNode restored = new ClassNode();
            new ClassReader(bytes).accept(restored, 0);
            validateIdentity(skeleton, restored);
            // When Mixin asks ModLauncher for a class before the protected JAR has
            // entered the GAME layer, ModLauncher deliberately supplies a synthetic
            // Java-8 Object node. The authenticated container is authoritative in
            // that case; a real skeleton still receives the full shape check.
            if (!isSyntheticMissingClass(skeleton)) validateShape(skeleton, restored);
            if (Boolean.getBoolean("genius.protection.probe"))
                System.err.println("GENESIS_PROTECTION restored=" + skeleton.name.replace('/', '.'));
            return restored;
        } catch (ProtectionException e) {
            throw e;
        } catch (Exception e) {
            throw new ProtectionException("Unable to restore protected class " + skeleton.name, e);
        } finally {
            if (bytes != null) Arrays.fill(bytes, (byte) 0);
        }
    }

    private static void validateIdentity(ClassNode skeleton, ClassNode restored) {
        if (!Objects.equals(skeleton.name, restored.name) || restored.version != ProtectionProtocol.CLASS_VERSION)
            throw new ProtectionException("Protected class identity mismatch: " + skeleton.name);
    }

    private static boolean isSyntheticMissingClass(ClassNode node) {
        return node.version == Opcodes.V1_8 && node.access == 0 && node.signature == null
                && "java/lang/Object".equals(node.superName) && node.interfaces.isEmpty()
                && node.fields.isEmpty() && node.methods.isEmpty();
    }

    private static void validateShape(ClassNode skeleton, ClassNode restored) {
        List<String> mismatches = new ArrayList<>();
        if (!Objects.equals(skeleton.name, restored.name)) mismatches.add("name");
        if (skeleton.version != restored.version)
            mismatches.add("version=" + skeleton.version + "/" + restored.version);
        if (skeleton.access != restored.access)
            mismatches.add("access=" + Integer.toHexString(skeleton.access) + "/" + Integer.toHexString(restored.access));
        if (!Objects.equals(skeleton.signature, restored.signature)) mismatches.add("signature");
        if (!Objects.equals(skeleton.superName, restored.superName)) mismatches.add("superName");
        if (!skeleton.interfaces.equals(restored.interfaces)) mismatches.add("interfaces");
        if (!fieldShape(skeleton.fields).equals(fieldShape(restored.fields))) mismatches.add("fields");
        List<String> skeletonMethods = methodShape(skeleton.methods);
        List<String> restoredMethods = methodShape(restored.methods);
        if (!skeletonMethods.equals(restoredMethods)) {
            List<String> missing = new ArrayList<>(restoredMethods); missing.removeAll(skeletonMethods);
            List<String> added = new ArrayList<>(skeletonMethods); added.removeAll(restoredMethods);
            mismatches.add("methods(missing=" + missing + ",added=" + added + ")");
        }
        if (!mismatches.isEmpty())
            throw new ProtectionException("Protected class metadata mismatch (" + String.join(",", mismatches)
                    + "): " + skeleton.name);
    }
    private static List<String> fieldShape(List<FieldNode> fields) {
        return fields.stream().map(field -> field.access + ":" + field.name + ":" + field.desc + ":" + field.signature)
                .sorted().toList();
    }
    private static List<String> methodShape(List<MethodNode> methods) {
        return methods.stream().map(method -> method.access + ":" + method.name + ":" + method.desc + ":"
                + method.signature + ":" + String.join(",", method.exceptions)).sorted().toList();
    }
    @Override public TransformerVoteResult castVote(ITransformerVotingContext context) { return TransformerVoteResult.YES; }
    @Override public Set<Target> targets() {
        return internalTargets.stream().map(name -> name.replace('/', '.')).map(Target::targetClass)
                .collect(Collectors.toUnmodifiableSet());
    }
}
