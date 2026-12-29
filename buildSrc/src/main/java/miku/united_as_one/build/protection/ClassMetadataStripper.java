package miku.united_as_one.build.protection;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;

/** Removes source and debugger metadata without renaming Forge-visible symbols. */
public final class ClassMetadataStripper {
    private ClassMetadataStripper() {}

    public static byte[] strip(byte[] classBytes) {
        ClassReader reader = new ClassReader(classBytes);
        ClassWriter writer = new ClassWriter(0);
        reader.accept(writer, ClassReader.SKIP_DEBUG);
        return writer.toByteArray();
    }
}
