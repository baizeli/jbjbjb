import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.ZipFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Exercises packaged timestamp expressions after EndingLibrary's real transformer runs. */
public final class SpellHudClockCompatibilityTest implements Opcodes {
    private static final String HUD = "miku/united_as_one/genesis/client/spellhud/";
    private static final String MIXIN = "miku/united_as_one/genesis/mixin/ironsspellbooks/gui/";
    private static final String EVENT_UTIL = "com/mega/endinglib/util/asm/EventUtil";
    private static final String TIME_CONTEXT = "com/mega/endinglib/util/time/TimeContext$Both";

    public static void main(String[] args) throws Exception {
        try (ZipFile artifact = new ZipFile(Path.of(args[0]).toFile());
             ZipFile ending = new ZipFile(Path.of(args[1]).toFile())) {
            // Select production SRG names without booting the Minecraft launcher.
            Class.forName("com.mega.endinglib.util.MCMapping")
                    .getField("isWorkingspace").setInt(null, 2);
            Object processor = Class.forName("com.mega.endinglib.util.asm.MillisTimeRedirector")
                    .getConstructor().newInstance();
            Class<?> phaseType = Class.forName("cpw.mods.modlauncher.serviceapi.ILaunchPluginService$Phase");
            Object before = phaseType.getField("BEFORE").get(null);
            Method process = processor.getClass().getMethod("processClass", phaseType,
                    ClassNode.class, Type.class, AtomicBoolean.class);

            Map<String, String[]> samples = new LinkedHashMap<>();
            samples.put("wheel", new String[]{MIXIN + "SpellWheelSelectionMixin", "geniusGenesis$recordWheelSelection"});
            samples.put("scroll", new String[]{MIXIN + "SpellScrollSelectionMixin", "geniusGenesis$recordScrollSelection"});
            samples.put("frame", new String[]{HUD + "SpellCardHudOverlay", "render"});
            // Toggle and visibility read the engine state. Casting and the cards advance
            // together on the frame clock. No other raw clock may enter either path.
            for (var entry : artifact.stream().filter(e -> e.getName().endsWith(".class")
                    && (e.getName().startsWith(HUD) || e.getName().startsWith(MIXIN))).toList()) {
                String owner = entry.getName().substring(0, entry.getName().length() - 6);
                if (owner.equals(HUD + "SpellCardHudClock")) continue;
                for (MethodNode method : read(artifact, owner).methods) {
                    for (AbstractInsnNode node : method.instructions) {
                        if (node instanceof MethodInsnNode call && (call.owner.equals("net/minecraft/Util")
                                && (call.name.equals("getMillis") || call.name.equals("m_137550_"))
                                || call.owner.equals("java/lang/System") && call.name.equals("currentTimeMillis"))) {
                            throw new AssertionError("Raw clock in " + owner + "." + method.name);
                        }
                    }
                }
            }

            for (boolean transform : new boolean[]{false, true}) {
                ClassWriter probes = newClass("ClockProbes");
                for (var sample : samples.entrySet()) {
                    MethodNode code = new MethodNode(ACC_PUBLIC | ACC_STATIC, sample.getKey(), "()J", null, null);
                    copyClockExpression(artifact, sample.getValue()[0], sample.getValue()[1], code,
                            transform, processor, before, process);
                    code.visitInsn(LRETURN);
                    code.accept(probes);
                }
                probes.visitEnd();
                Map<String, byte[]> fixtures = clockFixtures(ending);
                fixtures.put("ClockProbes", probes.toByteArray());
                ClassLoader loader = new ClassLoader(SpellHudClockCompatibilityTest.class.getClassLoader()) {
                    @Override protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                        synchronized (getClassLoadingLock(name)) {
                            byte[] bytes = fixtures.get(name.replace('.', '/'));
                            if (bytes == null) return super.loadClass(name, resolve);
                            Class<?> type = findLoadedClass(name);
                            if (type == null) type = defineClass(name, bytes, 0, bytes.length);
                            if (resolve) resolveClass(type);
                            return type;
                        }
                    }
                };
                Class<?> probe = loader.loadClass("ClockProbes");
                Map<String, Long> readings = new LinkedHashMap<>();
                for (String name : samples.keySet())
                    readings.put(name, (long) probe.getMethod(name).invoke(null));
                System.out.println(Path.of(args[0]).getFileName() + " EndingLibrary=" + transform + " " + readings);
                long frame = readings.get("frame");
                for (var reading : readings.entrySet()) {
                    if (reading.getValue() != frame)
                        throw new AssertionError(reading.getKey() + " uses " + reading.getValue()
                                + " ms, but the render frame uses " + frame + " ms");
                }
            }
        }
        System.out.println("Packaged HUD clocks remain consistent with EndingLibrary: PASS");
    }

    private static void copyClockExpression(ZipFile artifact, String owner, String method,
            MethodNode out, boolean transform, Object processor, Object before, Method process) throws Exception {
        ClassNode node = read(artifact, owner);
        if (transform) process.invoke(processor, before, node, Type.getObjectType(owner), new AtomicBoolean());
        MethodNode source = node.methods.stream().filter(m -> m.name.equals(method)).findFirst().orElseThrow();
        for (AbstractInsnNode instruction : source.instructions) {
            if (!(instruction instanceof MethodInsnNode call)) continue;
            if (call.owner.equals(HUD + "SpellCardHudClock") && call.name.equals("nowMillis")) {
                copyClockExpression(artifact, call.owner, call.name, out, transform, processor, before, process);
                return;
            }
            if (call.owner.equals("net/minecraft/Util") && call.desc.equals("()J")
                    && (call.name.equals("getMillis") || call.name.equals("m_137550_"))) {
                out.instructions.add(call.clone(new HashMap<>()));
                AbstractInsnNode next = call.getNext();
                if (next instanceof MethodInsnNode redirected && redirected.owner.equals(EVENT_UTIL))
                    out.instructions.add(redirected.clone(new HashMap<>()));
                return;
            }
        }
        throw new AssertionError("No timestamp expression found in " + owner + "." + method);
    }

    private static Map<String, byte[]> clockFixtures(ZipFile ending) throws Exception {
        Map<String, byte[]> fixtures = new HashMap<>();
        // Controlled Minecraft clock and virtual clock stand in for a running game and its time-stop state.
        ClassWriter util = newClass("net/minecraft/Util");
        for (String method : new String[]{"getMillis", "m_137550_"}) {
            var code = util.visitMethod(ACC_PUBLIC | ACC_STATIC, method, "()J", null, null);
            code.visitCode();
            code.visitLdcInsn(10_000L);
            code.visitInsn(LRETURN);
            code.visitMaxs(0, 0);
            code.visitEnd();
        }
        util.visitEnd();
        fixtures.put("net/minecraft/Util", util.toByteArray());
        ClassWriter context = newClass(TIME_CONTEXT);
        context.visitField(ACC_PUBLIC | ACC_STATIC, "timeStopModifyMillis", "J", null, 4_000L).visitEnd();
        context.visitEnd();
        fixtures.put(TIME_CONTEXT, context.toByteArray());
        // Execute the actual getMillis implementation, isolated from unrelated Minecraft-dependent methods.
        ClassWriter event = newClass(EVENT_UTIL);
        read(ending, EVENT_UTIL).methods.stream().filter(m -> m.name.equals("getMillis") && m.desc.equals("(J)J"))
                .findFirst().orElseThrow().accept(event);
        event.visitEnd();
        fixtures.put(EVENT_UTIL, event.toByteArray());
        return fixtures;
    }

    private static ClassWriter newClass(String name) {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(V17, ACC_PUBLIC, name, null, "java/lang/Object", null);
        return writer;
    }

    private static ClassNode read(ZipFile jar, String name) throws Exception {
        var entry = jar.getEntry(name + ".class");
        if (entry == null) throw new AssertionError("Missing " + name + " in " + jar.getName());
        try (var stream = jar.getInputStream(entry)) {
            ClassNode node = new ClassNode();
            new ClassReader(stream).accept(node, 0);
            return node;
        }
    }
}
