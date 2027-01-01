package miku.united_as_one.genesis.content.entity.protected_zombie;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.VarHandle;
import java.security.SecureRandom;
import net.minecraft.nbt.CompoundTag;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

final class ProtectedHealthManager {
    private static final String TRUSTED = ProtectedHealthManager.class.getPackageName() + ".";
    private static final ClassLoader LOADER = ProtectedHealthManager.class.getClassLoader();
    private static final StackWalker WALKER = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final long TAG_KEY = 0x6A09E667F3BCC909L;
    private static final VarHandle NONCE;
    private static final String SAVE_KEY = "GenesisProtectedHealth";
    private static final MethodHandle READ, WRITE;
    static {
        try {
            MethodHandles.Lookup lookup = MethodHandles.lookup();
            Class<?> gate = lookup.defineHiddenClass(gateBytes(), true, MethodHandles.Lookup.ClassOption.NESTMATE).lookupClass();
            READ = lookup.findStatic(gate, "read", MethodType.methodType(float.class, Object.class));
            WRITE = lookup.findStatic(gate, "write", MethodType.methodType(void.class, Object.class, float.class));
            NONCE = MethodHandles.privateLookupIn(ProtectedZombieDummy.class, lookup)
                    .findVarHandle(ProtectedZombieDummy.class, "protectedNonce", long.class);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private ProtectedHealthManager() {}

    static float read(ProtectedZombieDummy entity) {
        try {
            return (float) READ.invokeExact((Object) entity);
        } catch (Throwable e) {
            throw fail(e);
        }
    }

    static float initialize(ProtectedZombieDummy entity) {
        NONCE.setVolatile(entity, newNonce());
        return write(entity, ReverseHealthMath.full(ProtectedZombieDummy.PROTECTED_MAX));
    }

    static void save(ProtectedZombieDummy entity, CompoundTag tag) {
        CompoundTag state = new CompoundTag();
        state.putLong("Nonce", (long) NONCE.getVolatile(entity));
        state.putString("Value", entity.encodedHealth());
        tag.put(SAVE_KEY, state);
    }

    static float restore(ProtectedZombieDummy entity, CompoundTag tag) {
        CompoundTag state = tag.getCompound(SAVE_KEY);
        long nonce = state.getLong("Nonce");
        if (nonce == 0) {
            return initialize(entity);
        }
        NONCE.setVolatile(entity, nonce);
        entity.setEncodedHealth(state.getString("Value"));
        // Reuse the live validation path, including recovery for invalid state.
        return read(entity);
    }

    static float damage(ProtectedZombieDummy entity, float amount) {
        return write(entity, ReverseHealthMath.damage(read(entity), amount));
    }

    static float heal(ProtectedZombieDummy entity, float amount) {
        float before = read(entity);
        float after = ReverseHealthMath.heal(before, amount, ProtectedZombieDummy.PROTECTED_MAX);
        return after == before ? before : write(entity, after);
    }

    private static float write(ProtectedZombieDummy entity, float value) {
        try {
            WRITE.invokeExact((Object) entity, value);
            return value;
        } catch (Throwable e) {
            throw fail(e);
        }
    }

    private static float read0(Object entity) {
        if (!trusted() || !(entity instanceof ProtectedZombieDummy c)) return 0;
        try {
            String[] fields = ProtectedHealthCipher.decrypt(c.encodedHealth()).split(":", -1);
            if (fields.length != 3) return initialize(c);
            long nonce = Long.parseUnsignedLong(fields[0], 16);
            int bits = Integer.parseUnsignedInt(fields[1], 16);
            long tag = Long.parseUnsignedLong(fields[2], 16);
            if (nonce != (long) NONCE.getVolatile(c) || tag != tag(nonce, bits)) return initialize(c);
            float value = Float.intBitsToFloat(bits);
            return Float.isFinite(value) && value <= 0 && value >= -ProtectedZombieDummy.PROTECTED_MAX ? value : initialize(c);
        } catch (RuntimeException e) {
            return initialize(c);
        }
    }
    private static void write0(Object entity, float value) {
        if (trusted() && entity instanceof ProtectedZombieDummy dummy) {
            long nonce = (long) NONCE.getVolatile(dummy);
            int bits = Float.floatToRawIntBits(value);
            String plain = Long.toUnsignedString(nonce, 16) + ':' + Integer.toUnsignedString(bits, 16)
                    + ':' + Long.toUnsignedString(tag(nonce, bits), 16);
            dummy.setEncodedHealth(ProtectedHealthCipher.encrypt(plain));
        }
    }

    private static long newNonce() {
        long value;
        do {
            value = RANDOM.nextLong();
        } while (value == 0);
        return value;
    }

    private static long tag(long nonce, int bits) {
        long z = nonce ^ TAG_KEY ^ Integer.toUnsignedLong(bits);
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
    private static boolean trusted() {
        return WALKER.walk(frames -> frames.map(StackWalker.StackFrame::getDeclaringClass)
                .filter(type -> type != ProtectedHealthManager.class && !type.isHidden()
                        && !type.getName().startsWith("java.lang.invoke."))
                .findFirst()
                .map(type -> type.getName().startsWith(TRUSTED) && type.getClassLoader() == LOADER)
                .orElse(false));
    }

    private static byte[] gateBytes() {
        String gate = TRUSTED.replace('.', '/') + "ProtectedHealthGate";
        String owner = ProtectedHealthManager.class.getName().replace('.', '/');
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V17, Opcodes.ACC_FINAL | Opcodes.ACC_SUPER | Opcodes.ACC_SYNTHETIC, gate, null, "java/lang/Object", null);
        MethodVisitor read = writer.visitMethod(Opcodes.ACC_STATIC, "read", "(Ljava/lang/Object;)F", null, null);
        read.visitCode(); read.visitVarInsn(Opcodes.ALOAD, 0); read.visitMethodInsn(Opcodes.INVOKESTATIC, owner, "read0", "(Ljava/lang/Object;)F", false); read.visitInsn(Opcodes.FRETURN); read.visitMaxs(1, 1); read.visitEnd();
        MethodVisitor write = writer.visitMethod(Opcodes.ACC_STATIC, "write", "(Ljava/lang/Object;F)V", null, null);
        write.visitCode(); write.visitVarInsn(Opcodes.ALOAD, 0); write.visitVarInsn(Opcodes.FLOAD, 1); write.visitMethodInsn(Opcodes.INVOKESTATIC, owner, "write0", "(Ljava/lang/Object;F)V", false); write.visitInsn(Opcodes.RETURN); write.visitMaxs(2, 2); write.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    private static RuntimeException fail(Throwable e) {
        if (e instanceof RuntimeException r) return r;
        if (e instanceof Error x) throw x;
        return new IllegalStateException(e);
    }
}
