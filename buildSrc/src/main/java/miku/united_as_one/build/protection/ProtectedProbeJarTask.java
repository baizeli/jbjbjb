package miku.united_as_one.build.protection;

import org.gradle.api.DefaultTask;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.provider.SetProperty;
import org.gradle.api.tasks.*;
import org.gradle.work.DisableCachingByDefault;
import org.objectweb.asm.ClassReader;

import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.zip.*;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;

/** Native build pipeline; defaults to probe mode. ProtectedJarTask enables full release policy. */
@DisableCachingByDefault(because = "Every build creates a new secret key and a matching Native binary")
public abstract class ProtectedProbeJarTask extends DefaultTask {
    private static final String ELDRITCH_ROOT = "miku/united_as_one/genesis/api/spell/eldritch/";
    private static final String GENESIS_CORE = ELDRITCH_ROOT + "genesis_core.dll";
    private static final String BOOTSTRAP_PNG = "assets/genius_genesis/textures/misc/white.png";
    @InputFile @PathSensitive(PathSensitivity.NONE) public abstract RegularFileProperty getSourceJar();
    @OutputFile public abstract RegularFileProperty getOutputJar();
    @OutputFile public abstract RegularFileProperty getReportFile();
    @Input public abstract Property<String> getModId();
    @Input public abstract Property<String> getModVersion();
    @Input public abstract Property<String> getEdition();
    @Input public abstract SetProperty<String> getProtectedNames();
    @Input public abstract Property<Boolean> getRelease();
    @Input public abstract Property<Boolean> getProtectAll();
    @Input public abstract Property<Boolean> getEncryptTextures();
    @Input public abstract SetProperty<String> getObfuscationClasses();
    @Input public abstract Property<String> getWindowsBuilder();
    @InputFile @PathSensitive(PathSensitivity.NONE) public abstract RegularFileProperty getSigningKey();

    public ProtectedProbeJarTask() {
        getOutputs().upToDateWhen(task -> false);
        getProtectedNames().convention(Set.of());
        getEdition().convention("native-protected");
        getRelease().convention(false); getProtectAll().convention(false); getEncryptTextures().convention(false);
        getObfuscationClasses().convention(Set.of());
        getWindowsBuilder().convention("");
    }

    @TaskAction public void protect() throws Exception {
        NativeBuildSupport.requireBuilders(getRelease().get(), getWindowsBuilder().get());
        if (getRelease().get() && (!getProtectAll().get() || !getEncryptTextures().get()))
            throw new IOException("release requires full business-class and texture protection");
        if (!getModId().get().equals("genius_genesis")) throw new IOException("unexpected protected mod ID");
        Path source = getSourceJar().get().getAsFile().toPath();
        Path output = getOutputJar().get().getAsFile().toPath().toAbsolutePath();
        if (!output.getFileName().toString().contains("genius_genesis"))
            throw new IOException("protected artifact name must contain genius_genesis for Forge service/mod discovery");
        if (source.toAbsolutePath().equals(output)) throw new IOException("source and protected output must differ");
        byte[] key = new byte[32];
        SecureRandom random = new SecureRandom();
        random.nextBytes(key);
        byte[] containerId = new byte[ContainerFormat.CONTAINER_ID_SIZE];
        random.nextBytes(containerId);
        String id = UUID.randomUUID().toString().replace("-", "");
        Path root = getProject().getRootDir().toPath();
        Path parent = getProject().getLayout().getBuildDirectory().dir("protection/work").get().getAsFile().toPath();
        Path work = NativeBuildSupport.createWork(parent);
        Path temporary = null;
        Map<String, byte[]> originals = new LinkedHashMap<>();
        try (ProtectedContainerWriter writer = new ProtectedContainerWriter(key, getModId().get(), getModVersion().get(),
                id, containerId, random);
             ZipFile input = new ZipFile(source.toFile())) {
            validateModMetadata(input);
            if (!Set.of("native-protected", "pure-java-protected").contains(getEdition().get()))
                throw new IOException("unknown protected edition");
            boolean inputHasGenesisCore = input.getEntry(GENESIS_CORE) != null;
            if (getEdition().get().equals("native-protected") != inputHasGenesisCore)
                throw new IOException("protected edition and genesis_core.dll contents disagree");
            Set<String> found = new HashSet<>();
            Set<String> entries = new HashSet<>();
            Map<String, byte[]> skeletons = new LinkedHashMap<>();
            var enumeration = input.entries();
            while (enumeration.hasMoreElements()) {
                ZipEntry entry = enumeration.nextElement();
                if (!entries.add(entry.getName())) throw new IOException("duplicate ZIP entry: " + entry.getName());
                if (entry.getName().startsWith("protection/")) throw new IOException("input is already protected");
                if (!entry.getName().endsWith(".class")) continue;
                String name = entry.getName().substring(0, entry.getName().length() - 6);
                if (!name.startsWith("miku/united_as_one/genesis/")) {
                    if (getProtectedNames().get().contains(name)) throw new IOException("cannot encrypt bootstrap or dependencies");
                    continue;
                }
                if (!getProtectAll().get() && !getProtectedNames().get().contains(name)) continue;
                byte[] original;
                try (InputStream stream = input.getInputStream(entry)) {
                    original = stream.readNBytes(ContainerFormat.MAX_CLASS_CIPHERTEXT_SIZE + 1);
                }
                if (original.length > ContainerFormat.MAX_CLASS_CIPHERTEXT_SIZE)
                    throw new IOException("oversized class");
                if (!new ClassReader(original).getClassName().equals(name)) throw new IOException("class entry/name mismatch");
                if (new ClassReader(original).readShort(6) != ContainerFormat.CLASS_VERSION)
                    throw new IOException("protected business class must target Java 17: " + name);
                originals.put(name, original);
                found.add(name);
            }
            if (found.isEmpty() || (!getProtectAll().get() && !found.equals(getProtectedNames().get())))
                throw new IOException("input is missing selected protected classes");
            Map<String, byte[]> stripped = new LinkedHashMap<>();
            originals.forEach((name, bytes) -> stripped.put(name, ClassMetadataStripper.strip(bytes)));
            originals.values().forEach(bytes -> Arrays.fill(bytes, (byte) 0));
            originals.clear(); originals.putAll(stripped);
            if (!getObfuscationClasses().get().isEmpty()) {
                if (!getProtectAll().get()) throw new IOException("batch obfuscation requires full protection scope");
                Map<String, byte[]> remapped = new ChineseClassObfuscator(getObfuscationClasses().get()).obfuscateAll(originals);
                originals.values().forEach(bytes -> Arrays.fill(bytes, (byte) 0));
                originals.clear(); originals.putAll(remapped);
            }
            for (var record : originals.entrySet()) {
                byte[] skeleton = ClassSkeletonizer.skeletonize(record.getValue());
                var scan = ClassLeakScanner.scan(record.getValue(), skeleton);
                if (!scan.clean()) throw new IOException("skeleton leakage " + record.getKey() + ": " + scan.findings());
                skeletons.put(record.getKey() + ".class", skeleton);
                writer.add(record.getKey(), ContainerFormat.CLASS_VERSION, record.getValue());
            }
            if (!entries.contains("miku/united_as_one/core/GenesisTransformationService.class")
                    || !entries.contains("miku/united_as_one/core/protection/ServiceModCompatibility.class"))
                throw new IOException("missing protection bootstrap");
            byte[] container = writer.finish();
            Map<String, byte[]> pngCovers = readMiscPngCovers(input);
            ProtectedPngShardWriter.Result protectedShards = ProtectedPngShardWriter.write(
                    container, getModId().get(), getModVersion().get(), random, pngCovers);
            RandomResourceLayout resourceLayout = RandomResourceLayout.create(getModId().get(), random);
            String classIndexPath = resourceLayout.classIndex();
            Arrays.fill(container, (byte) 0);
            Path header = NativeBuildSupport.writeHeader(work, key, id);
            getLogger().lifecycle("Building Native protection ({} classes; mode={})", found.size(), getRelease().get() ? "release" : "probe");
            Map<String, byte[]> libraries = new LinkedHashMap<>();
            List<ProtectionBootstrapDescriptor.NativeEntry> nativeEntries = new ArrayList<>();
            Path nativeLibrary = NativeBuildSupport.buildFor(root, work, header, getWindowsBuilder().get());
            byte[] nativeBytes = Files.readAllBytes(nativeLibrary);
            String nativePath = ELDRITCH_ROOT + nativeLibrary.getFileName();
            libraries.put(nativePath, nativeBytes);
            nativeEntries.add(new ProtectionBootstrapDescriptor.NativeEntry(1, 1,
                    nativePath, HexFormat.of().parseHex(NativeBinary.hash(nativeBytes))));
            Path signingKey = getSigningKey().get().getAsFile().toPath().toRealPath();
            Path projectRoot = getProject().getRootDir().toPath().toRealPath();
            if (signingKey.startsWith(projectRoot))
                throw new IOException("protection signing private key must be outside the repository");
            Map<String, byte[]> protectedTextures = new LinkedHashMap<>();
            if (getEncryptTextures().get()) {
                List<BufferedImage> decoyMothers = readDecoyMothers(root);
                byte[] buildId = HexFormat.of().parseHex(id);
                enumeration = input.entries();
                while (enumeration.hasMoreElements()) {
                    ZipEntry entry = enumeration.nextElement();
                    String path = entry.getName();
                    if (entry.isDirectory() || !path.startsWith("assets/genius_genesis/textures/") || !path.endsWith(".png")) continue;
                    if (path.contains("..") || path.contains("//")
                            || !path.matches("assets/genius_genesis/textures/[\\p{L}\\p{N}_./-]+\\.png"))
                        throw new IOException("invalid PNG resource path: " + path);
                    byte[] png;
                    try (InputStream stream = input.getInputStream(entry)) { png = stream.readNBytes(ContainerFormat.MAX_CLASS_CIPHERTEXT_SIZE + 1); }
                    try {
                        if (png.length < 8 || png[0] != (byte) 137 || png[1] != 80 || png[2] != 78 || png[3] != 71
                                || png[4] != 13 || png[5] != 10 || png[6] != 26 || png[7] != 10)
                            throw new IOException("source texture is not a valid PNG: " + path);
                        byte[] encrypted = BuildTextureRecordFormat.encrypt(path, png, key, writer.reserveNonce());
                        byte[] decoded = BuildTextureRecordFormat.decrypt(encrypted, path, key);
                        try { if (!Arrays.equals(decoded, png)) throw new IOException("texture build round trip failed"); }
                        finally { Arrays.fill(decoded, (byte) 0); }
                        byte[] carrier = TextureDecoyFactory.create(path, buildId, decoyMothers);
                        byte[] classCarrier = protectedShards.shards().get(path);
                        if (classCarrier != null)
                            carrier = ProtectedPngShardWriter.png(carrier,
                                    ProtectedPngShardWriter.readPrivateChunk(classCarrier));
                        protectedTextures.put(path, ProtectedPngChunks.replace(carrier,
                                Map.of(ProtectedPngChunks.TEXTURE_DATA, encrypted)));
                    } finally { Arrays.fill(png, (byte) 0); }
                }
            }
            byte[] coreBytes = inputHasGenesisCore ? read(input, GENESIS_CORE, 64 * 1024 * 1024) : null;
            if (coreBytes != null)
                nativeEntries.add(new ProtectionBootstrapDescriptor.NativeEntry(2, 1, GENESIS_CORE,
                        HexFormat.of().parseHex(NativeBinary.hash(coreBytes))));
            var descriptor = new ProtectionBootstrapDescriptor.Descriptor(4,
                    getEdition().get().equals("native-protected") ? 1 : 2, !getRelease().get(),
                    HexFormat.of().parseHex(id), getModId().get(), getModVersion().get(), classIndexPath,
                    resourceLayout.inventory(), resourceLayout.signature(), nativeEntries);
            byte[] descriptorBytes = ProtectionBootstrapDescriptor.encode(descriptor);
            Map<String, byte[]> shardPayloads = new LinkedHashMap<>(protectedShards.shards());
            shardPayloads.replaceAll((path, bytes) -> protectedTextures.getOrDefault(path, bytes));
            byte[] bootstrapCarrier = shardPayloads.get(BOOTSTRAP_PNG);
            if (bootstrapCarrier == null) throw new IOException("bootstrap PNG is not a class carrier");
            bootstrapCarrier = ProtectedPngChunks.merge(bootstrapCarrier,
                    Map.of(ProtectedPngChunks.BOOTSTRAP, descriptorBytes));
            shardPayloads.put(BOOTSTRAP_PNG, bootstrapCarrier);
            if (protectedTextures.containsKey(BOOTSTRAP_PNG)) protectedTextures.put(BOOTSTRAP_PNG, bootstrapCarrier);

            Map<String, byte[]> signedPayloads = new LinkedHashMap<>();
            signedPayloads.put(classIndexPath, protectedShards.index());
            signedPayloads.putAll(libraries);
            signedPayloads.putAll(protectedTextures);
            signedPayloads.putAll(shardPayloads);
            if (coreBytes != null) signedPayloads.put(GENESIS_CORE, coreBytes);
            for (String bootstrap : SIGNED_BOOTSTRAP_CLASSES)
                signedPayloads.put(bootstrap, read(input, bootstrap, ContainerFormat.MAX_CLASS_CIPHERTEXT_SIZE));
            for (String entry : entries) {
                if (!entry.endsWith("/") && (entry.startsWith("META-INF/jarjar/")
                         || entry.startsWith("data/genius_genesis/genius_genesis_config/item_shader_effects/")
                        || (entry.startsWith("miku/united_as_one/core/protection/") && entry.endsWith(".class"))
                        || SIGNED_RUNTIME_METADATA.contains(entry)))
                    signedPayloads.put(entry, read(input, entry, ContainerFormat.MAX_CONTAINER_SIZE));
            }
            signedPayloads.put("META-INF/services/cpw.mods.modlauncher.api.ITransformationService",
                    "miku.united_as_one.core.GenesisTransformationService\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            ProtectedManifestSigner.SignedManifest signedManifest = ProtectedManifestSigner.sign(
                    signedPayloads, id, getEdition().get(), signingKey);

            Files.createDirectories(output.getParent());
            temporary = Files.createTempFile(output.getParent(), "protected-", ".jar.tmp");
            int textures = protectedTextures.size();
            try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(temporary))) {
                enumeration = input.entries();
                while (enumeration.hasMoreElements()) {
                    ZipEntry entry = enumeration.nextElement();
                    if (entry.isDirectory()) continue;
                    if (entry.getName().equals("miku/united_as_one/core/ProtectedModLocator.class")) continue;
                    if (entry.getName().equals("META-INF/services/cpw.mods.modlauncher.api.ITransformationService"))
                        continue;
                    if (entry.getName().matches("(?i)META-INF/[^/]+\\.(SF|RSA|DSA|EC)"))
                        throw new IOException("signed input JAR must be rebuilt unsigned before protection");
                    if (entry.getName().matches("(?i).*\\.(java|kt|pdb|hpp|h|cpp|c|class~)$")
                            || entry.getName().endsWith("/key.properties"))
                        throw new IOException("source or build-secret file in input JAR: " + entry.getName());
                    if (shardPayloads.containsKey(entry.getName())) {
                        add(zip, entry.getName(), shardPayloads.get(entry.getName()));
                        continue;
                    }
                    if (getEncryptTextures().get() && entry.getName().startsWith("assets/genius_genesis/textures/")
                            && entry.getName().endsWith(".png")) {
                        String path = entry.getName();
                        add(zip, path, protectedTextures.get(path));
                        continue;
                    }
                    ZipEntry copy = new ZipEntry(entry.getName());
                    copy.setTime(0);
                    zip.putNextEntry(copy);
                    if (skeletons.containsKey(entry.getName())) zip.write(skeletons.get(entry.getName()));
                    else try (InputStream stream = input.getInputStream(entry)) { stream.transferTo(zip); }
                    zip.closeEntry();
                }
                add(zip, classIndexPath, protectedShards.index());
                for (var shard : shardPayloads.entrySet())
                    if (!entries.contains(shard.getKey())) add(zip, shard.getKey(), shard.getValue());
                add(zip, "META-INF/services/cpw.mods.modlauncher.api.ITransformationService",
                        "miku.united_as_one.core.GenesisTransformationService\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
                add(zip, resourceLayout.inventory(), signedManifest.manifest());
                add(zip, resourceLayout.signature(), signedManifest.signature());
                for (var library : libraries.entrySet()) add(zip, library.getKey(), library.getValue());
            }
            ProtectedArchiveVerifier.verify(temporary, getRelease().get());
            try { Files.move(temporary, output, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temporary, output, StandardCopyOption.REPLACE_EXISTING); }
            Path report = getReportFile().get().getAsFile().toPath();
            Files.createDirectories(report.getParent());
            Files.writeString(report, "mode=" + (getRelease().get() ? "release" : "probe")
                    + "\nedition=" + getEdition().get() + "\nbackend=NATIVE\nbuildId=" + id
                    + "\nprotectedClasses=" + found.size() + "\nprotectedTextures=" + textures
                    + "\nartifactSha256=" + NativeBinary.hash(Files.readAllBytes(output))
                    + "\nstaticLeakScan=PASS\nforgeCompatibility=NOT_TESTED\n");
            getLogger().lifecycle("Native artifact: {} ({} protected classes, {} textures; runtime acceptance separate)", output, found.size(), textures);
        } finally {
            Arrays.fill(key, (byte) 0);
            Arrays.fill(containerId, (byte) 0);
            originals.values().forEach(bytes -> Arrays.fill(bytes, (byte) 0));
            if (temporary != null) Files.deleteIfExists(temporary);
            NativeBuildSupport.cleanup(parent, work);
        }
    }
    private void validateModMetadata(ZipFile input) throws IOException {
        ZipEntry entry = input.getEntry("META-INF/mods.toml");
        if (entry == null || input.getEntry("META-INF/MANIFEST.MF") == null) throw new IOException("not a normal Forge mod JAR");
        try (InputStream stream = input.getInputStream(entry)) {
            byte[] bytes = stream.readNBytes(1024 * 1024 + 1);
            if (bytes.length > 1024 * 1024) throw new IOException("oversized mods.toml");
            var metadata = org.tomlj.Toml.parse(new String(bytes, java.nio.charset.StandardCharsets.UTF_8));
            if (metadata.hasErrors()) throw new IOException("invalid mods.toml");
            var mods = metadata.getArray("mods");
            if (mods == null || mods.size() != 1 || !getModId().get().equals(mods.getTable(0).getString("modId"))
                    || !getModVersion().get().equals(mods.getTable(0).getString("version")))
                throw new IOException("protected input mod ID/version does not match this build");
        }
    }
    private static List<BufferedImage> readDecoyMothers(Path root) throws IOException {
        List<BufferedImage> images = new ArrayList<>();
        for (String name : List.of("7.jpg", "8.jpg")) {
            Path path = root.resolve("gradle/protection/decoys").resolve(name);
            BufferedImage image = ImageIO.read(path.toFile());
            if (image == null || image.getWidth() < 256 || image.getHeight() < 256)
                throw new IOException("invalid decoy mother image: " + path);
            images.add(image);
        }
        return List.copyOf(images);
    }
    private static void add(ZipOutputStream zip, String name, byte[] value) throws IOException {
        ZipEntry entry = new ZipEntry(name);
        entry.setTime(0);
        zip.putNextEntry(entry);
        zip.write(value);
        zip.closeEntry();
    }
    private static byte[] read(ZipFile zip, String name, int maximum) throws IOException {
        ZipEntry entry = zip.getEntry(name);
        if (entry == null || entry.isDirectory() || entry.getSize() > maximum)
            throw new IOException("missing signed payload: " + name);
        try (InputStream input = zip.getInputStream(entry)) {
            byte[] value = input.readNBytes(maximum + 1);
            if (value.length > maximum) throw new IOException("oversized signed payload: " + name);
            return value;
        }
    }

    private static Map<String, byte[]> readMiscPngCovers(ZipFile input) throws IOException {
        Map<String, byte[]> covers = new LinkedHashMap<>();
        var entries = input.entries();
        while (entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();
            String path = entry.getName();
            if (entry.isDirectory() || !path.startsWith(ProtectedPngShardWriter.COVER_PREFIX)
                    || !path.endsWith(".png")) continue;
            covers.put(path, read(input, path, ContainerFormat.MAX_CLASS_CIPHERTEXT_SIZE));
        }
        return covers;
    }
    private static final List<String> SIGNED_BOOTSTRAP_CLASSES = List.of(
            "miku/united_as_one/core/GenesisTransformationService.class",
            "miku/united_as_one/core/protection/NativeClassDecryptor.class",
            "miku/united_as_one/core/protection/ProtectedClassIndex.class",
            "miku/united_as_one/core/protection/ProtectedManifestVerifier.class",
            "miku/united_as_one/core/protection/ProtectedPngChunks.class",
            "miku/united_as_one/core/protection/ProtectedPngShardReader.class",
            "miku/united_as_one/core/protection/ProtectedGlslCarrierReader.class",
            "miku/united_as_one/core/protection/ProtectedTextureRecord.class",
            "miku/united_as_one/core/protection/NativeTextureResources.class",
            "miku/united_as_one/core/protection/ProtectionManifest.class",
            "miku/united_as_one/core/protection/ProtectionNativeLoader.class",
            "miku/united_as_one/core/protection/ProtectionResource.class",
            "miku/united_as_one/core/protection/ProtectionRuntime.class",
            "miku/united_as_one/core/protection/ProtectionTrustAnchor.class");
    private static final Set<String> SIGNED_RUNTIME_METADATA = Set.of(
            "META-INF/MANIFEST.MF", "META-INF/mods.toml", "META-INF/accesstransformer.cfg",
            "genius_genesis.mixins.json", "genius_genesis.protection.mixins.json", "pack.mcmeta");
}
