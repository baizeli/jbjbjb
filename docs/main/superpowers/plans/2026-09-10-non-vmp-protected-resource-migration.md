# Non-VMP Protected Resource Migration Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [x]`) syntax for tracking.

**Goal:** Replace the visible protection resource tree, `.sb` texture pairs, and `lib/` Native layout with signed randomized metadata, PNG/GLSL carriers, decoy PNGs, and the fixed `eldritch` Native path without depending on VMProtect.

**Architecture:** A signed binary bootstrap descriptor stored in `textures/misc/white.png` locates a randomized binary inventory, signature, and class index. Class records remain independently authenticated and are distributed across PNG chunks and inert GLSL comments; texture ciphertext is embedded in its decoy PNG and decoded by the existing resource hook. The Native bootstrap remains the only key holder, while Java plaintext buffers retain their existing short lifetime. Coarse-grained JNI algorithm migration and instrumentation launch rejection are explicitly deferred.

**Tech Stack:** Gradle 8.8, Java 17/21, ASM, ZIP/PNG binary formats, AES-256-GCM, HKDF-SHA-256, Ed25519, JNI, C++20, Forge 1.20.1/ModLauncher.

**Spec:** `docs/superpowers/specs/2026-09-09-protected-resource-camouflage-design.md`

## Global Constraints

- Work and commits stay on `master`.
- Do not modify or restore the user-staged deletion of `docs/superpowers/plans/2026-09-09-maximum-offline-protection.md`.
- The two unprotected editions keep ordinary resources and their current behavior.
- Protected editions must support Java 17 and Java 21, Windows x86-64, and Linux x86-64.
- Protected startup has no Java key and no decryption fallback.
- Protected JARs contain no root `protection/`, no `manifest.properties`, no `.sb`, and no Native file under `lib/`.
- Native resources use `miku/united_as_one/genesis/api/spell/eldritch/`.
- JarJar contents remain signed and are excluded from class encryption/obfuscation.
- Forge/Mixin class names and structural skeletons remain at their required JVM paths.
- JVM extraction resistance is a cost increase. It is not described or tested as absolute prevention.
- The Native UI protected edition keeps the Spell HUD engine in C++; the pure Java UI protected edition necessarily exposes its executable method representation to its controlling JVM.
- Decoy pixels are derived only from repository inputs under `build-support/decoys/`; protected source textures are never inputs to decoy generation.

---

### Task 1: Define the v3 binary bootstrap and PNG chunk codecs

**Files:**
- Create: `buildSrc/src/main/java/miku/united_as_one/build/protection/ProtectionBootstrapDescriptor.java`
- Create: `buildSrc/src/main/java/miku/united_as_one/build/protection/ProtectedPngChunks.java`
- Create: `buildSrc/src/test/java/miku/united_as_one/build/protection/ProtectionBootstrapDescriptorTest.java`
- Create: `src/main/java/miku/united_as_one/core/protection/ProtectionBootstrapDescriptor.java`
- Create: `src/main/java/miku/united_as_one/core/protection/ProtectedPngChunks.java`
- Modify: `src/main/java/miku/united_as_one/core/protection/ProtectionProtocol.java`

**Interfaces:**
- Produces: `ProtectionBootstrapDescriptor.encode(Descriptor): byte[]` and `decode(byte[]): Descriptor` in build and runtime code.
- Produces: `ProtectedPngChunks.replace(byte[] png, Map<Integer, byte[]> privateChunks): byte[]` and `read(byte[] png): Map<Integer, byte[]>`.
- Chunk kinds: `1=bootstrap`, `2=class`, `3=texture`; physical PNG chunk name is the ancillary/private/safe-to-copy name `ggCd`.

- [x] **Step 1: Write failing round-trip and rejection tests**

```java
@Test void descriptorRoundTripsWithoutFieldNames() throws Exception {
    var value = new ProtectionBootstrapDescriptor.Descriptor(3, 1, id16,
            "genius_genesis", "2.0", "data/genius_genesis/a9/f1.bin",
            "data/genius_genesis/72/c4.bin", "data/genius_genesis/0e/91.bin",
            List.of(new ProtectionBootstrapDescriptor.NativeEntry(1,
                    "miku/united_as_one/genesis/api/spell/eldritch/genesis_bootstrap.dll", sha256)));
    byte[] encoded = ProtectionBootstrapDescriptor.encode(value);
    assertEquals(value, ProtectionBootstrapDescriptor.decode(encoded));
    assertFalse(new String(encoded, StandardCharsets.ISO_8859_1).contains("manifest"));
}

@Test void pngCodecRejectsDuplicatePrivateKindsAndTrailingBytes() {
    assertThrows(IOException.class, () -> ProtectedPngChunks.read(pngWithDuplicateKind));
    assertThrows(IOException.class, () -> ProtectedPngChunks.read(pngWithTrailingBytes));
}
```

### Task 2: Randomize signed metadata and move Native resources

**Files:**
- Create: `buildSrc/src/main/java/miku/united_as_one/build/protection/RandomResourceLayout.java`
- Modify: `buildSrc/src/main/java/miku/united_as_one/build/protection/ProtectedProbeJarTask.java`
- Modify: `buildSrc/src/main/java/miku/united_as_one/build/protection/ProtectedArchiveVerifier.java`
- Modify: `buildSrc/src/main/java/miku/united_as_one/build/protection/ProtectedManifestSigner.java`
- Modify: `src/main/java/miku/united_as_one/core/protection/ProtectionRuntime.java`
- Modify: `src/main/java/miku/united_as_one/core/protection/ProtectionManifest.java`
- Modify: `src/main/java/miku/united_as_one/core/protection/ProtectedManifestVerifier.java`
- Modify: `src/main/java/miku/united_as_one/core/protection/ProtectionNativeLoader.java`
- Modify: `src/main/java/miku/united_as_one/genesis/client/spellhud/nativebridge/NativeLibraryLoader.java`
- Modify: `build.gradle`
- Modify: `scripts/verify-jar-editions.ps1`
- Test: `buildSrc/src/test/java/miku/united_as_one/build/protection/ProtectionBuildPolicyTest.java`

**Interfaces:**
- Consumes: Task 1 descriptor and PNG codec.
- Produces: `RandomResourceLayout.create(String modId, SecureRandom random)` values for index, inventory, and signature paths.
- Produces: `ProtectionRuntime.bootstrap()` using only the descriptor inside `assets/genius_genesis/textures/misc/white.png`.

- [x] **Step 1: Add failing artifact-layout assertions**

```java
assertFalse(entries.stream().anyMatch(p -> p.startsWith("protection/")));
assertFalse(entries.stream().anyMatch(p -> p.endsWith("manifest.properties")));
assertFalse(entries.stream().anyMatch(p -> p.matches("lib/(genesis_.*\\.dll|libgenesis_.*\\.so)")));
assertTrue(entries.contains("miku/united_as_one/genesis/api/spell/eldritch/genesis_bootstrap.dll"));
assertEquals(3, randomizedDataEntries.size());
```

- [x] **Step 2: Run the policy test and confirm the old layout fails**

Run: `./gradlew.bat -p buildSrc test --tests "*ProtectionBuildPolicyTest" --console=plain`

Expected: failure lists root `protection/` and `lib/genesis_bootstrap.dll`.

- [x] **Step 3: Replace properties bootstrap with randomized binary resources**

Generate three distinct paths with 16 random bytes for directory and file components under `data/genius_genesis/`. Sign the binary descriptor, index, Native files, JarJar metadata, service entry, required runtime classes, PNG/GLSL carriers, and encrypted textures. Insert the descriptor into `white.png` only after all final paths and Native hashes are known. Reject any collision with source ZIP entries. Move `genesis_core.dll` to the same `eldritch` root in the unprotected Native UI JAR and update `NativeLibraryLoader`; this path rule applies to every JAR that contains a Native library.

Use these exact Native constants in build and runtime code:

```java
static final String ELDRITCH_ROOT = "miku/united_as_one/genesis/api/spell/eldritch/";
static final String WINDOWS_BOOTSTRAP = ELDRITCH_ROOT + "genesis_bootstrap.dll";
static final String LINUX_BOOTSTRAP = ELDRITCH_ROOT + "libgenesis_bootstrap.so";
static final String WINDOWS_CORE = ELDRITCH_ROOT + "genesis_core.dll";
```

- [x] **Step 4: Make the verifier reject every legacy marker**

Reject root `protection/`, `manifest.properties`, `.sb`, `lib/genesis_*.dll`, `lib/libgenesis_*.so`, missing descriptor, unsigned paths, duplicate ZIP entries, and an index/inventory/signature path outside `data/genius_genesis/`.

- [x] **Step 5: Run policy, signature, and archive verification tests**

Run: `./gradlew.bat -p buildSrc test --tests "*ProtectionBuildPolicyTest" --tests "*ProtectedManifestSignerTest" --console=plain`

Expected: all selected tests pass.

- [x] **Step 6: Commit metadata and Native relocation**

```powershell
git add buildSrc/src/main/java/miku/united_as_one/build/protection src/main/java/miku/united_as_one/core/protection build.gradle scripts/verify-jar-editions.ps1 buildSrc/src/test/java/miku/united_as_one/build/protection/ProtectionBuildPolicyTest.java
git commit -m "feat: hide protected metadata and relocate natives"
```

### Task 3: Embed encrypted textures in decoy PNGs and remove `.sb`

**Files:**
- Create: `build-support/decoys/7.jpg`
- Create: `build-support/decoys/8.jpg`
- Create: `buildSrc/src/main/java/miku/united_as_one/build/protection/TextureDecoyFactory.java`
- Create: `buildSrc/src/main/java/miku/united_as_one/build/protection/BuildTextureRecordFormat.java`
- Create: `buildSrc/src/test/java/miku/united_as_one/build/protection/ProtectedTextureCarrierTest.java`
- Create: `src/main/java/miku/united_as_one/core/protection/ProtectedTextureRecord.java`
- Modify: `buildSrc/src/main/java/miku/united_as_one/build/protection/ProtectedProbeJarTask.java`
- Modify: `src/main/java/miku/united_as_one/core/protection/NativeTextureResources.java`
- Modify: `src/main/java/miku/united_as_one/core/protection/ProtectedTextureDecoder.java`
- Delete: `buildSrc/src/main/java/miku/united_as_one/build/protection/BuildSbTextureFormat.java`
- Delete: `src/main/java/miku/united_as_one/core/protection/SbTextureFormat.java`

**Interfaces:**
- Consumes: `ProtectedPngChunks` texture kind from Task 1.
- Produces: `TextureDecoyFactory.create(String logicalPath, byte[] buildId, List<BufferedImage> motherImages): byte[]`.
- Produces: `ProtectedTextureDecoder.decode(byte[] carrierPng, String logicalPath): byte[]`.

- [x] **Step 1: Write failing PNG carrier tests**

```java
@Test void carrierIsPreviewableButDoesNotExposeOriginalPixels() throws Exception {
    byte[] carrier = protect("assets/genius_genesis/textures/item/test.png", originalPng);
    assertNotNull(ImageIO.read(new ByteArrayInputStream(carrier)));
    assertFalse(Arrays.equals(pixels(originalPng), pixels(carrier)));
    assertArrayEquals(originalPng, decryptTextureChunk(carrier));
}

@Test void protectedArchiveContainsNoSbEntries() {
    assertTrue(entries.stream().noneMatch(path -> path.endsWith(".sb")));
}
```

- [x] **Step 2: Run the carrier test and confirm `.sb` behavior fails it**

Run: `./gradlew.bat -p buildSrc test --tests "*ProtectedTextureCarrierTest" --console=plain`

Expected: failure because the task emits marker PNGs and separate `.sb` entries.

- [x] **Step 3: Implement deterministic per-build decoy generation**

Copy the two reviewed 1080×1080 JPG mother images from `C:\Users\Administrator\Desktop\data\7.jpg` and `8.jpg` into `build-support/decoys/`. Decode only those repository inputs with `ImageIO`; never pass a protected source texture to the decoy factory. Derive a seed from `SHA-256(buildId || logicalPath)`, choose output width and height independently from `64, 96, 128, 192, 256`, then apply seeded crop, mirror, channel/hue adjustment, low-opacity noise, and an optional generated alpha mask. Encode as a normal RGBA PNG and reject any 16×16 output.

- [x] **Step 4: Put ciphertext in the PNG and update runtime interception**

Encrypt the complete original PNG using the existing per-resource AAD and Native key, put the result in PNG private kind `3`, and put class chunks in kind `2` when the same PNG is also a class carrier. `NativeTextureResources.open` must parse a standard PNG: return it unchanged when no authenticated texture chunk exists, otherwise request Native decryption and return a `ClearingStream` over the original bytes. Remove all `.sb` lookup and emission code.

- [x] **Step 5: Run carrier, resource, and full buildSrc tests**

Run: `./gradlew.bat -p buildSrc test --tests "*ProtectedTextureCarrierTest" --tests "*ProtectedPngShardTest" --console=plain`

Run: `./gradlew.bat -p buildSrc test --console=plain`

Expected: tests pass; generated protected archive has zero `.sb` entries.

- [x] **Step 6: Commit embedded texture protection**

```powershell
git add buildSrc/src/main/java/miku/united_as_one/build/protection buildSrc/src/test/java/miku/united_as_one/build/protection src/main/java/miku/united_as_one/core/protection
git commit -m "feat: embed protected textures in decoy pngs"
```

### Task 4: Add inert GLSL class carriers

**Files:**
- Create: `buildSrc/src/main/java/miku/united_as_one/build/protection/ProtectedGlslCarrier.java`
- Create: `buildSrc/src/test/java/miku/united_as_one/build/protection/ProtectedGlslCarrierTest.java`
- Create: `src/main/java/miku/united_as_one/core/protection/ProtectedGlslCarrierReader.java`
- Modify: `buildSrc/src/main/java/miku/united_as_one/build/protection/ProtectedPngShardWriter.java`
- Modify: `src/main/java/miku/united_as_one/core/protection/ProtectedClassIndex.java`
- Modify: `buildSrc/src/main/java/miku/united_as_one/build/protection/ProtectedShardIndexReader.java`

**Interfaces:**
- Produces: `ProtectedGlslCarrier.write(Stage stage, List<byte[]> records, SecureRandom random): byte[]`.
- Produces: `ProtectedGlslCarrierReader.read(InputStream source, int offset, int length): byte[]`.
- Extends each class-index location with carrier type `1=PNG`, `2=VSH`, `3=FSH`.

- [x] **Step 1: Write failing carrier round-trip tests**

```java
@Test void glslLooksValidAndRoundTrips() throws Exception {
    byte[] glsl = ProtectedGlslCarrier.write(Stage.VERTEX, List.of(record), seededRandom());
    String text = new String(glsl, StandardCharsets.US_ASCII);
    assertTrue(text.startsWith("#version 150\n"));
    assertTrue(text.contains("void main()"));
    assertFalse(text.contains("class"));
    assertArrayEquals(record, ProtectedGlslCarrier.read(glsl).getFirst());
}
```

- [x] **Step 2: Run the focused test and confirm it fails for missing carrier support**

Run: `./gradlew.bat -p buildSrc test --tests "*ProtectedGlslCarrierTest" --console=plain`

Expected: compilation fails for missing GLSL carrier classes.

- [x] **Step 3: Implement bounded GLSL comments and index locations**

Use `#version 150`, a minimal `main`, ASCII-only natural identifiers, and Base64URL lines of exactly 96 characters except the final line. Place records only inside one block comment bounded by random 12-character ASCII sentinels. Do not generate shader program JSON. Limit GLSL payloads to 10% of total class ciphertext and 2 MiB per file; keep the rest in binary PNG chunks.

- [x] **Step 4: Run GLSL, index, and PNG tests**

Run: `./gradlew.bat -p buildSrc test --tests "*ProtectedGlslCarrierTest" --tests "*ProtectedPngShardTest" --console=plain`

Expected: all selected tests pass and every class-index record resolves to its original ciphertext.

- [x] **Step 5: Commit GLSL camouflage carriers**

```powershell
git add buildSrc/src/main/java/miku/united_as_one/build/protection buildSrc/src/test/java/miku/united_as_one/build/protection src/main/java/miku/united_as_one/core/protection
git commit -m "feat: scatter class records through glsl carriers"
```

### Task 5: Build and validate the four formal non-VMP editions

**Files:**
- Modify: `scripts/tests/ProtectedArtifactTamperMatrix.java`
- Modify: `scripts/tests/ProtectedArtifactNativeProbe.java`
- Modify: `scripts/verify-protected-release.ps1`
- Modify: `scripts/verify-protected-release.sh`
- Modify: `scripts/build-four-release-editions.ps1`
- Modify: `.idea/runConfigurations/Build_All_Four_Release.xml`
- Modify: `scripts/setup-protection-wsl.ps1`

**Interfaces:**
- Consumes: Tasks 1-4 complete protocol.
- Produces: exactly four formal artifacts in `build/libs`: Native UI and pure-Java UI, each unprotected and protected.
- Uses `D:\dhahdaeiofhuioae` for Gradle, temporary verification files, WSL Ubuntu, and the WSL swap file.

- [x] **Step 1: Extend and run the tamper matrix**

The matrix mutates the bootstrap PNG, randomized index, inventory, signature, PNG class carrier, GLSL carrier, texture record, Native files, bootstrap class, JarJar metadata/library, Mixin metadata, and shader-effect configuration. The current generated artifact rejects all 14 cases.

- [x] **Step 2: Validate the exact Windows artifact on Java 17 and Java 21**

The standalone verifier loads the bootstrap DLL from `eldritch`, verifies the signed inventory, restores all 374 protected classes and all 364 encrypted textures, and clears plaintext buffers. The current probe passes on the D-drive Java 17 and Java 21 installations.

- [x] **Step 3: Remove local-edition shortcuts and configure the formal IDEA build**

Keep only `构建：四版本（正式发布）` as the four-edition shortcut. Internal probe tasks may remain for build-system regression checks, but they are never copied to `build/libs` and are deleted after verification.

- [x] **Step 4: Configure the Linux Native environment on D drive**

The setup script installs Ubuntu at `D:\dhahdaeiofhuioae\wsl\Ubuntu`; `.wslconfig` places its swap file below the same root. The build bridge uses Ubuntu, OpenJDK 17, CMake, Ninja, `strip`, and the Linux JNI headers.

- [ ] **Step 5: Restart Windows and provision WSL**

Windows currently reports the WSL component installation as pending reboot. After the user restarts Windows, run:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/setup-protection-wsl.ps1
```

Expected: Ubuntu is registered on D drive and the Linux x86-64 Native toolchain self-test passes.

- [ ] **Step 6: Build the four formal editions**

Run from IDEA or the command line:

```powershell
$env:GRADLE_USER_HOME='D:\dhahdaeiofhuioae'
.\gradlew.bat buildAllFourReleaseEditions -PspellHudSkipPureJavaCompanion=true --console=plain
```

Expected: two unprotected JARs and two cross-platform protected JARs are written to `build/libs`; protected JARs contain both Windows and Linux bootstrap libraries.

- [ ] **Step 7: Run formal acceptance**

Run the Windows and Linux Java 17/21 Native checks, Forge Windows client/server and Linux server checks, then the production client at `D:\mc\.minecraft`. Preserve logs and measured performance reports. Do not mark the artifacts ready until `verifyProtectionAcceptance` reports no missing gates.

- [x] **Step 2: Run tests and confirm they fail because the codecs do not exist**

Run: `./gradlew.bat -p buildSrc test --tests "*ProtectionBootstrapDescriptorTest" --console=plain`

Expected: compilation fails for missing `ProtectionBootstrapDescriptor` and `ProtectedPngChunks`.

- [x] **Step 3: Implement strict length-bounded codecs**

```java
public record Descriptor(int protocol, int edition, byte[] buildId, String modId,
        String modVersion, String classIndex, String inventory, String signature,
        List<NativeEntry> natives) {}
public record NativeEntry(int platform, String path, byte[] sha256) {}

public static byte[] encode(Descriptor value) throws IOException;
public static Descriptor decode(byte[] bytes) throws IOException;
```

Use unsigned 16-bit UTF-8 lengths, exactly 16 BuildId bytes, exactly 32 hash bytes, a 64 KiB descriptor limit, strict UTF-8 decoding, duplicate-platform rejection, and `data/genius_genesis/` path confinement. `ProtectedPngChunks` must verify signature, CRC of every chunk, IHDR first, one IEND, no bytes after IEND, one record per private kind, and a 64 MiB per-record limit.

- [x] **Step 4: Run the focused test and all buildSrc tests**

Run: `./gradlew.bat -p buildSrc test --tests "*ProtectionBootstrapDescriptorTest" --console=plain`

Run: `./gradlew.bat -p buildSrc test --console=plain`

Expected: both commands pass.

- [x] **Step 5: Commit the protocol foundation**

```powershell
git add buildSrc/src/main/java/miku/united_as_one/build/protection/ProtectionBootstrapDescriptor.java buildSrc/src/main/java/miku/united_as_one/build/protection/ProtectedPngChunks.java buildSrc/src/test/java/miku/united_as_one/build/protection/ProtectionBootstrapDescriptorTest.java src/main/java/miku/united_as_one/core/protection/ProtectionBootstrapDescriptor.java src/main/java/miku/united_as_one/core/protection/ProtectionProtocol.java
git commit -m "feat: add hidden protection bootstrap format"
```
