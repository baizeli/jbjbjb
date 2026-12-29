package miku.united_as_one.build.protection;

import org.gradle.api.DefaultTask;
import org.gradle.api.file.*;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.*;
import org.gradle.work.DisableCachingByDefault;

import java.io.*;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import java.util.zip.*;

/** Freezes a protected artifact and extracts the Windows DLLs for manual VMProtect processing. */
@DisableCachingByDefault(because = "Every manual VMProtect handoff is intentionally one-use")
public abstract class PrepareManualVmpTask extends DefaultTask {
    @InputFile @PathSensitive(PathSensitivity.NONE) public abstract RegularFileProperty getArchive();
    @OutputDirectory public abstract DirectoryProperty getSessionsDirectory();
    @Input public abstract Property<Boolean> getAllowProbe();
    public PrepareManualVmpTask() { getAllowProbe().convention(false); getOutputs().upToDateWhen(t -> false); }

    @TaskAction public void prepare() throws Exception {
        Path archive = getArchive().get().getAsFile().toPath().toRealPath();
        Map<String, String> verified = ProtectedArchiveVerifier.verify(archive, !getAllowProbe().get());
        String id = verified.get("buildId");
        Properties manifest = new Properties();
        try (ZipFile zip = new ZipFile(archive.toFile())) {
            manifest.load(new ByteArrayInputStream(read(zip, "protection/manifest.properties")));
            String edition = manifest.getProperty("edition");
            Path session = getSessionsDirectory().get().getAsFile().toPath().resolve(id).resolve(edition).toAbsolutePath().normalize();
            if (Files.exists(session.resolve(ManualVmpSession.REQUEST))) throw new IOException("VMProtect session is not reusable: " + session);
            Files.createDirectories(session.resolve("input/windows"));
            Files.createDirectories(session.resolve("output/windows"));
            Files.copy(archive, session.resolve("base.jar"), StandardCopyOption.COPY_ATTRIBUTES);
            Map<String, byte[]> inputs = new LinkedHashMap<>();
            inputs.put("genesis_bootstrap.dll", read(zip, "lib/genesis_bootstrap.dll"));
            if (edition.equals("native-protected")) inputs.put("genesis_core.dll", read(zip, "lib/genesis_core.dll"));
            for (var input : inputs.entrySet()) Files.write(session.resolve("input/windows").resolve(input.getKey()), input.getValue(), StandardOpenOption.CREATE_NEW);
            Properties request = new Properties();
            request.setProperty("format", "1"); request.setProperty("state", "PREPARED");
            request.setProperty("buildId", id); request.setProperty("edition", edition);
            request.setProperty("createdUtc", Instant.now().toString());
            request.setProperty("base.sha256", NativeBinary.hash(Files.readAllBytes(archive)));
            for (var input : inputs.entrySet()) request.setProperty("input." + input.getKey() + ".sha256", NativeBinary.hash(input.getValue()));
            ManualVmpSession.writeRequest(session, request);
            getLogger().lifecycle("Manual VMProtect session prepared: {}", session);
            getLogger().lifecycle("Process every DLL in input/windows and save it with the same name in output/windows.");
        }
    }

    private static byte[] read(ZipFile zip, String name) throws IOException {
        ZipEntry entry = zip.getEntry(name);
        if (entry == null || entry.isDirectory() || entry.getSize() > 64L * 1024 * 1024) throw new IOException("missing or oversized entry: " + name);
        try (InputStream in = zip.getInputStream(entry)) { byte[] b = in.readNBytes(64 * 1024 * 1024 + 1); if (b.length > 64 * 1024 * 1024) throw new IOException("oversized entry"); return b; }
    }
}
