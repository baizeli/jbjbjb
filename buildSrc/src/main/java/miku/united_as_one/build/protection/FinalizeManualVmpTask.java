package miku.united_as_one.build.protection;

import org.gradle.api.DefaultTask;
import org.gradle.api.file.*;
import org.gradle.api.tasks.*;
import org.gradle.work.DisableCachingByDefault;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/** Verifies manually transformed DLLs, re-signs the inventory, and atomically emits the final JAR. */
@DisableCachingByDefault(because = "Consumes one-use manual output")
public abstract class FinalizeManualVmpTask extends DefaultTask {
    @InputDirectory @PathSensitive(PathSensitivity.NONE) public abstract DirectoryProperty getSessionDirectory();
    @OutputFile public abstract RegularFileProperty getOutputJar();
    @InputFile @PathSensitive(PathSensitivity.NONE) public abstract RegularFileProperty getSigningKey();
    public FinalizeManualVmpTask() { getOutputs().upToDateWhen(t -> false); }

    @TaskAction public void finish() throws Exception {
        Path session = getSessionDirectory().get().getAsFile().toPath().toRealPath();
        Properties request = ManualVmpSession.readRequest(session);
        if (!"PREPARED".equals(request.getProperty("state"))) throw new IOException("VMProtect session was already finalized or modified");
        Path base = session.resolve("base.jar");
        if (!NativeBinary.hash(Files.readAllBytes(base)).equals(request.getProperty("base.sha256"))) throw new IOException("session base JAR changed");
        String id = request.getProperty("buildId"), edition = request.getProperty("edition");
        Path signingKey = getSigningKey().get().getAsFile().toPath().toRealPath();
        if (signingKey.startsWith(getProject().getRootDir().toPath().toRealPath()))
            throw new IOException("protection signing private key must be outside the repository");
        List<String> dlls = edition.equals("native-protected")
                ? List.of("genesis_bootstrap.dll", "genesis_core.dll") : List.of("genesis_bootstrap.dll");
        Map<String, byte[]> replacements = new LinkedHashMap<>();
        for (String dll : dlls) {
            byte[] input = Files.readAllBytes(session.resolve("input/windows").resolve(dll));
            byte[] output = Files.readAllBytes(session.resolve("output/windows").resolve(dll));
            if (!NativeBinary.hash(input).equals(request.getProperty("input." + dll + ".sha256"))) throw new IOException("session input changed: " + dll);
            if (Arrays.equals(input, output)) throw new IOException("VMProtect output is unchanged: " + dll);
            NativeBinary.validate(output, true, dll.equals("genesis_bootstrap.dll") ? id : null);
            if (dll.equals("genesis_core.dll") && !NativeBinary.peExportNames(output).equals(Set.of("JNI_OnLoad")))
                throw new IOException("VMProtect genesis_core.dll must export only JNI_OnLoad");
            replacements.put("lib/" + dll, output);
        }
        Path output = getOutputJar().get().getAsFile().toPath().toAbsolutePath();
        Files.createDirectories(output.getParent());
        Path temporary = Files.createTempFile(output.getParent(), "vmp-final-", ".jar.tmp");
        try (ZipFile zip = new ZipFile(base.toFile())) {
            Properties manifest = new Properties(); manifest.load(new ByteArrayInputStream(read(zip, "protection/manifest.properties")));
            if (!id.equals(manifest.getProperty("buildId")) || !edition.equals(manifest.getProperty("edition"))) throw new IOException("session manifest mismatch");
            manifest.setProperty("native.windows.sha256", NativeBinary.hash(replacements.get("lib/genesis_bootstrap.dll")));
            manifest.setProperty("vmp", "true");
            for (String dll : dlls) manifest.setProperty("vmp." + dll + ".sha256", NativeBinary.hash(replacements.get("lib/" + dll)));
            ByteArrayOutputStream propertiesOut = new ByteArrayOutputStream();
            manifest.store(propertiesOut, "VMProtect-finalized Native protection; do not modify");
            byte[] properties = propertiesOut.toByteArray();
            List<String> signedPaths = ManualVmpSession.readSignedPaths(read(zip, "protection/manifest.bin"), id, edition);
            Map<String, byte[]> payloads = new LinkedHashMap<>();
            for (String path : signedPaths) payloads.put(path, path.equals("protection/manifest.properties") ? properties
                    : replacements.getOrDefault(path, read(zip, path)));
            ProtectedManifestSigner.SignedManifest signed = ProtectedManifestSigner.sign(payloads, id, edition, signingKey);
            try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(temporary))) {
                for (Enumeration<? extends ZipEntry> e = zip.entries(); e.hasMoreElements();) {
                    ZipEntry old = e.nextElement(); if (old.isDirectory()) continue;
                    String name = old.getName(); byte[] bytes;
                    if (name.equals("protection/manifest.properties")) bytes = properties;
                    else if (name.equals("protection/manifest.bin")) bytes = signed.manifest();
                    else if (name.equals("protection/manifest.sig")) bytes = signed.signature();
                    else bytes = replacements.getOrDefault(name, read(zip, name));
                    ZipEntry entry = new ZipEntry(name); entry.setTime(0); out.putNextEntry(entry); out.write(bytes); out.closeEntry();
                }
            }
        }
        try {
            ProtectedArchiveVerifier.verify(temporary, true);
            try (ZipFile jar = new ZipFile(temporary.toFile())) {
                for (var expected : replacements.entrySet()) if (!Arrays.equals(expected.getValue(), read(jar, expected.getKey())))
                    throw new IOException("final JAR changed VMProtect output: " + expected.getKey());
            }
            try { Files.move(temporary, output, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temporary, output, StandardCopyOption.REPLACE_EXISTING); }
            Properties completed = new Properties(); completed.putAll(request); completed.setProperty("state", "FINALIZED");
            completed.setProperty("final.sha256", NativeBinary.hash(Files.readAllBytes(output)));
            try (OutputStream out = Files.newOutputStream(session.resolve(ManualVmpSession.REQUEST), StandardOpenOption.TRUNCATE_EXISTING)) { completed.store(out, "Finalized manual VMProtect session"); }
            getLogger().lifecycle("Final VMProtect artifact: {}", output);
        } finally { Files.deleteIfExists(temporary); }
    }

    private static byte[] read(ZipFile zip, String name) throws IOException {
        ZipEntry entry = zip.getEntry(name); if (entry == null || entry.isDirectory() || entry.getSize() > 256L * 1024 * 1024) throw new IOException("missing or oversized entry: " + name);
        try (InputStream in = zip.getInputStream(entry)) { byte[] b = in.readNBytes(256 * 1024 * 1024 + 1); if (b.length > 256 * 1024 * 1024) throw new IOException("oversized entry"); return b; }
    }
}
