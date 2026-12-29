import miku.united_as_one.build.protection.ProtectedArchiveVerifier;
import miku.united_as_one.build.protection.ProtectedPngChunks;
import miku.united_as_one.build.protection.ProtectionBootstrapDescriptor;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/** Mutates every protection boundary and requires the clean build verifier to reject each artifact. */
public final class ProtectedArtifactTamperMatrix {
    public static void main(String[] args) throws Exception {
        if (args.length != 2) throw new IllegalArgumentException("archive report");
        Path archive = Path.of(args[0]).toRealPath(), report = Path.of(args[1]).toAbsolutePath();
        List<String> names = names(archive);
        ProtectionBootstrapDescriptor.Descriptor descriptor = descriptor(archive);
        LinkedHashMap<String, String> cases = new LinkedHashMap<>();
        add(cases, names, "bootstrap-descriptor", "assets/genius_genesis/textures/misc/white.png");
        add(cases, names, "signed-inventory", descriptor.inventory());
        add(cases, names, "signature", descriptor.signature());
        add(cases, names, "class-index", descriptor.classIndex());
        cases.put("class-png-shard", firstCarrier(archive));
        addFirst(cases, names, "class-glsl-carrier", "assets/genius_genesis/shaders/include/", ".vsh");
        cases.put("texture-png-record", firstTextureCarrier(archive));
        for (var nativeEntry : descriptor.natives())
            add(cases, names, "native-" + nativeEntry.kind() + "-" + nativeEntry.platform(), nativeEntry.path());
        add(cases, names, "bootstrap-class", "miku/united_as_one/core/protection/ProtectionRuntime.class");
        add(cases, names, "jarjar-metadata", "META-INF/jarjar/metadata.json");
        addFirst(cases, names, "jarjar-library", "META-INF/jarjar/", ".jar");
        add(cases, names, "mixin-metadata", "genius_genesis.mixins.json");
        addFirst(cases, names, "shader-effect-config",
                "data/genius_genesis/genius_genesis_config/item_shader_effects/", ".json");
        Path directory = Files.createTempDirectory("genesis-tamper-matrix-");
        try {
            for (var test : cases.entrySet()) {
                Path changed = directory.resolve(test.getKey() + ".jar");
                mutate(archive, changed, test.getValue());
                try {
                    ProtectedArchiveVerifier.verify(changed, false);
                    throw new AssertionError("tampering accepted: " + test.getKey() + " -> " + test.getValue());
                } catch (IOException expected) {
                    System.out.println("TAMPER_REJECTED " + test.getKey() + " entry=" + test.getValue());
                }
            }
            Properties result = new Properties(); result.setProperty("result", "PASS");
            result.setProperty("cases", Integer.toString(cases.size()));
            Files.createDirectories(report.getParent());
            try (OutputStream out = Files.newOutputStream(report)) { result.store(out, "Protected artifact tamper matrix"); }
            System.out.println("TAMPER_MATRIX_PASS cases=" + cases.size());
        } finally {
            try (var walk = Files.walk(directory)) {
                walk.sorted(Comparator.reverseOrder()).forEach(path -> { try { Files.deleteIfExists(path); } catch (IOException ignored) {} });
            }
        }
    }

    private static void add(Map<String, String> cases, List<String> names, String label, String path) throws IOException {
        if (!names.contains(path)) throw new IOException("required tamper target missing: " + path);
        cases.put(label, path);
    }
    private static void addFirst(Map<String, String> cases, List<String> names, String label, String prefix, String suffix) throws IOException {
        String path = names.stream().filter(n -> n.startsWith(prefix) && n.endsWith(suffix)).findFirst()
                .orElseThrow(() -> new IOException("required tamper target missing: " + prefix + "*" + suffix));
        cases.put(label, path);
    }
    private static List<String> names(Path archive) throws IOException {
        try (ZipFile zip = new ZipFile(archive.toFile())) {
            List<String> result = new ArrayList<>(); zip.stream().filter(e -> !e.isDirectory()).forEach(e -> result.add(e.getName())); return result;
        }
    }
    private static String firstCarrier(Path archive) throws IOException {
        try (ZipFile zip = new ZipFile(archive.toFile())) {
            for (Enumeration<? extends ZipEntry> entries = zip.entries(); entries.hasMoreElements();) {
                ZipEntry entry = entries.nextElement();
                if (!entry.getName().startsWith("assets/genius_genesis/textures/misc/")
                        || !entry.getName().endsWith(".png")) continue;
                try (DataInputStream in = new DataInputStream(zip.getInputStream(entry))) {
                    if (!Arrays.equals(in.readNBytes(8), new byte[]{(byte)137,80,78,71,13,10,26,10})) continue;
                    while (in.available() > 0) {
                        int length = in.readInt(); byte[] type = in.readNBytes(4);
                        if (length < 0 || type.length != 4) break;
                        in.skipNBytes((long) length + 4);
                        if (Arrays.equals(type, new byte[]{'g','g','C','D'})) return entry.getName();
                    }
                }
            }
        }
        throw new IOException("required protected PNG carrier missing");
    }
    private static String firstTextureCarrier(Path archive) throws IOException {
        try (ZipFile zip = new ZipFile(archive.toFile())) {
            for (Enumeration<? extends ZipEntry> entries = zip.entries(); entries.hasMoreElements();) {
                ZipEntry entry = entries.nextElement();
                if (!entry.getName().startsWith("assets/genius_genesis/textures/")
                        || !entry.getName().endsWith(".png")) continue;
                try (InputStream input = zip.getInputStream(entry)) {
                    byte[] png = input.readNBytes(128 * 1024 * 1024 + 1);
                    if (png.length <= 128 * 1024 * 1024
                            && ProtectedPngChunks.readOptional(png).containsKey(ProtectedPngChunks.TEXTURE_DATA))
                        return entry.getName();
                } catch (IOException ignored) { }
            }
        }
        throw new IOException("required encrypted texture PNG missing");
    }
    private static ProtectionBootstrapDescriptor.Descriptor descriptor(Path archive) throws IOException {
        try (ZipFile zip = new ZipFile(archive.toFile())) {
            byte[] png = read(zip, "assets/genius_genesis/textures/misc/white.png");
            byte[] bytes = ProtectedPngChunks.read(png).get(ProtectedPngChunks.BOOTSTRAP);
            if (bytes == null) throw new IOException("bootstrap descriptor missing");
            return ProtectionBootstrapDescriptor.decode(bytes);
        }
    }
    private static byte[] read(ZipFile zip, String path) throws IOException {
        ZipEntry entry = zip.getEntry(path);
        if (entry == null || entry.getSize() > 128L * 1024 * 1024) throw new IOException("missing/oversized " + path);
        try (InputStream input = zip.getInputStream(entry)) { return input.readAllBytes(); }
    }
    private static void mutate(Path source, Path output, String target) throws IOException {
        boolean found = false;
        try (ZipFile input = new ZipFile(source.toFile()); ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(output))) {
            for (Enumeration<? extends ZipEntry> entries = input.entries(); entries.hasMoreElements();) {
                ZipEntry old = entries.nextElement(); if (old.isDirectory()) continue;
                byte[] value;
                try (InputStream in = input.getInputStream(old)) { value = in.readAllBytes(); }
                if (old.getName().equals(target)) {
                    if (value.length == 0) throw new IOException("empty tamper target: " + target);
                    value[value.length / 2] ^= 1; found = true;
                }
                ZipEntry entry = new ZipEntry(old.getName()); entry.setTime(0); zip.putNextEntry(entry); zip.write(value); zip.closeEntry();
            }
        }
        if (!found) throw new IOException("tamper target disappeared: " + target);
    }
}
