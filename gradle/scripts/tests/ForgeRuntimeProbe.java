import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.regex.Pattern;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/** Launches a real protected mod JAR, verifies restoration, and stops only its own child. */
public final class ForgeRuntimeProbe {
    public static void main(String[] args) throws Exception {
        if (args.length != 6) throw new IllegalArgumentException("javaHome vmArgs programArgs gameDir log server|client");
        boolean client = args[5].equals("client");
        if (!client && !args[5].equals("server")) throw new IllegalArgumentException("invalid probe side");
        Path game = Path.of(args[3]).toAbsolutePath();
        if (!client && (!Files.isRegularFile(game.resolve("eula.txt"))
                || Files.readAllLines(game.resolve("eula.txt")).stream().noneMatch(s -> s.trim().equals("eula=true"))))
            throw new IOException("Server EULA has not been accepted in the source project");
        Path log = Path.of(args[4]).toAbsolutePath(); Files.createDirectories(log.getParent());
        String java = Path.of(args[0], "bin", System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java").toString();
        Process versionProcess = new ProcessBuilder(java, "-XshowSettings:properties", "-version").redirectErrorStream(true).start();
        String versionOutput = new String(versionProcess.getInputStream().readNBytes(64 * 1024), StandardCharsets.UTF_8);
        if (!versionProcess.waitFor(10, TimeUnit.SECONDS) || versionProcess.exitValue() != 0) throw new IOException("cannot determine target JVM version");
        var versionMatch = Pattern.compile("java.specification.version\\s*=\\s*(\\d+)").matcher(versionOutput);
        if (!versionMatch.find()) throw new IOException("target JVM did not report its version");
        String javaMajor = versionMatch.group(1);
        if (!Set.of("17", "21").contains(javaMajor)) throw new IOException("expected Java 17 or 21");
        List<Path> candidates;
        try (var jars = Files.list(game.resolve("mods"))) {
            candidates = jars.filter(p -> p.getFileName().toString().contains("genius_genesis") && p.toString().endsWith(".jar")).toList();
        }
        if (candidates.size() != 1) throw new IOException("expected exactly one Genius Genesis probe JAR");
        String artifactHash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(candidates.get(0))));
        List<String> command = new ArrayList<>(List.of(java, "-Xmx4G", "-Dgenius.protection.probe=true",
                "-Dgenius.protection.probe.exit=true", "@" + Path.of(args[1]).toAbsolutePath()));
        for (String argument : Files.readAllLines(Path.of(args[2]), StandardCharsets.UTF_8)) {
            String trimmed = argument.trim();
            if (!trimmed.isEmpty() && !trimmed.startsWith("#")) command.add(argument);
        }
        ProcessBuilder builder = new ProcessBuilder(command).directory(game.toFile()).redirectErrorStream(true);
        builder.environment().remove("MOD_CLASSES"); // Do not inject unprotected main output as a mod.
        Set<String> restored = ConcurrentHashMap.newKeySet();
        AtomicBoolean nativeLoaded = new AtomicBoolean(), ready = new AtomicBoolean(), failed = new AtomicBoolean();
        AtomicLong readyNanos = new AtomicLong(); long started = System.nanoTime();
        Process process = builder.start();
        ExecutorService reader = Executors.newSingleThreadExecutor();
        Future<?> reading = reader.submit(() -> {
            try (BufferedReader input = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
                 BufferedWriter output = Files.newBufferedWriter(log, StandardCharsets.UTF_8)) {
                String line;
                while ((line = input.readLine()) != null) {
                    output.write(line); output.newLine(); output.flush();
                    if (line.contains("GENESIS_PROTECTION native=loaded")) nativeLoaded.set(true);
                    int marker = line.indexOf("GENESIS_PROTECTION restored=");
                    if (marker >= 0) restored.add(line.substring(marker + "GENESIS_PROTECTION restored=".length()).trim());
                    if (line.contains("protected class was not transformed") || line.contains("Failed to create mod instance")
                            || line.contains("Native texture authentication failed")
                            || line.contains("Unable to initialize Native protection")) failed.set(true);
                    if (client ? line.contains("GENESIS_PROTECTION client=title_ready") : line.contains("For help, type \"help\"")) {
                        if (ready.compareAndSet(false, true)) {
                            readyNanos.set(System.nanoTime() - started);
                            if (!client) {
                                process.getOutputStream().write("stop\n".getBytes(StandardCharsets.UTF_8));
                                process.getOutputStream().flush();
                            }
                        }
                    }
                }
            } catch (IOException e) { throw new UncheckedIOException(e); }
        });
        try {
            if (!process.waitFor(180, TimeUnit.SECONDS)) throw new IOException("Forge probe timed out; see " + log);
            reading.get(10, TimeUnit.SECONDS);
            Set<String> required = new HashSet<>(List.of("miku.united_as_one.genesis.Genesis",
                    "miku.united_as_one.genesis.mixin.ironsspellbooks.api.spells.SpellRarityMixin",
                    "miku.united_as_one.genesis.content.effect.chaos.WarpedBarrierEffect"));
            if (client) required.add("miku.united_as_one.genesis.client.spellhud.SpellCardAnimationState");
            if (process.exitValue() != 0 || !ready.get() || !nativeLoaded.get() || failed.get() || !restored.containsAll(required))
                throw new IOException("Forge acceptance failed: exit=" + process.exitValue() + ", ready=" + ready + ", Native="
                        + nativeLoaded + ", restored=" + restored + "; see " + log);
            Properties report = new Properties(); report.setProperty("result", "PASS");
            report.setProperty("kind", "forge"); report.setProperty("javaMajor", javaMajor);
            report.setProperty("platform", System.getProperty("os.name").startsWith("Windows") ? "windows" : "linux");
            report.setProperty("artifactSha256", artifactHash);
            report.setProperty("side", args[5]); report.setProperty("javaHome", args[0]);
            report.setProperty("readyMillis", Long.toString(Duration.ofNanos(readyNanos.get()).toMillis()));
            report.setProperty("restoredClasses", Integer.toString(restored.size()));
            try (var out = Files.newOutputStream(log.resolveSibling(log.getFileName() + ".properties"))) { report.store(out, "Real Forge process acceptance"); }
            System.out.println("FORGE_PROTECTION_ACCEPTANCE_PASS " + args[5]);
        } finally {
            if (process.isAlive()) {
                process.descendants().forEach(ProcessHandle::destroyForcibly);
                process.destroyForcibly().waitFor();
            }
            reader.shutdownNow();
        }
    }
}
