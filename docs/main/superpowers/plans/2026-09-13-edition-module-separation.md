# Genius Genesis Edition Module Separation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan.

**Goal:** Move the protection runtime and native Iron's Spells UI out of the base source tree, then build and production-test four isolated single-JAR editions.

**Architecture:** `src/main` becomes the pure-Java base. `modules/protection` is included only by protected builds, and `modules/native-ui` is included only by native UI builds. Each edition runs in its own nested Gradle invocation so compile/resource outputs cannot leak across editions; protected packaging continues to place its transformation service at the JAR top level.

**Tech Stack:** Gradle/Groovy, Forge 1.20.1 and ModDevGradle, Java 17, PowerShell, CMake/Ninja, C++/JNI, Windows x86-64, WSL Ubuntu/Linux x86-64.

**Spec:** `docs/superpowers/specs/2026-09-13-edition-module-separation-design.md`

## Global Constraints

- Work on the existing `master` checkout because the user explicitly requested all subsequent work on `master`.
- Keep Gradle caches, WSL files, native staging, and temporary files under `D:\dhahdaeiofhuioae` or the repository `build` directory.
- Preserve unrelated staged changes in `docs/superpowers/plans/2026-09-09-maximum-offline-protection.md` and `libs/genius_genesis-1.20.1-forge-2.0-pure-java-protected.jar`.
- Do not claim Linux native UI support: `genesis_core` remains Windows x86-64; the protection bootstrap remains Windows/Linux x86-64.
- Do not commit generated JARs, DLLs, SO files, Gradle output, Minecraft logs, or production-instance backups.

---

### Task 1: Lock the four-edition artifact contract with failing checks

**Files:**
- Modify: `scripts/verify-jar-editions.ps1`
- Create: `scripts/tests/verify-edition-source-boundaries.ps1`

**Step 1: Extend the JAR matrix test**

Check all four final artifact names. Assert that both unprotected editions omit the ModLauncher service, `miku/united_as_one/core/**`, the protection Mixin config, and both bootstrap libraries. Assert that both pure-Java UI editions omit `genesis_core.dll` and native-only implementation classes. Assert that both native UI editions contain `miku/united_as_one/genesis/api/spell/eldritch/genesis_core.dll`. Assert that protected editions contain the transformation service, protected Mixin config, randomized data metadata, and Windows/Linux bootstrap libraries.

**Step 2: Add a source-boundary test**

Make a PowerShell test that fails if `src/main/java/miku/united_as_one/core`, `native/protection`, or `pure-java/src/main` exists after migration, or if protected/native module roots are missing. Also fail if base Java imports `miku.united_as_one.core` or native-only loader types.

**Step 3: Run the tests to confirm RED**

Run:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/tests/verify-edition-source-boundaries.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/verify-jar-editions.ps1 -SkipBuild
```

Expected: the source-boundary test reports the legacy mixed directories, and the JAR test reports CoreMod entries in the unprotected pure-Java artifact.

**Step 4: Commit only the test files**

```powershell
git add -- scripts/verify-jar-editions.ps1 scripts/tests/verify-edition-source-boundaries.ps1
git commit --only -m "test: enforce edition module boundaries" -- scripts/verify-jar-editions.ps1 scripts/tests/verify-edition-source-boundaries.ps1
```

### Task 2: Move the protection implementation into its module

**Files:**
- Move: `src/main/java/miku/united_as_one/core/**` to `modules/protection/src/main/java/miku/united_as_one/core/**`
- Move: `src/main/resources/genius_genesis.protection.mixins.json` to `modules/protection/src/main/resources/genius_genesis.protection.mixins.json`
- Move: `native/protection/**` to `modules/protection/native/**`
- Modify: `scripts/build-protection-windows.ps1`
- Modify: `scripts/build-protection-linux.sh`
- Modify: `scripts/build-protection-wsl.ps1`
- Modify: `buildSrc/src/main/java/miku/united_as_one/build/protection/NativeBuildSupport.java`
- Modify: `build.gradle`

**Step 1: Move tracked source and resource files**

Use `git mv` for tracked files. Keep package names unchanged because the transformation service identity and JNI symbols depend on them.

**Step 2: Point native builders at the module**

Update all Windows, Linux, and WSL source/staging paths from `native/protection` and the old Java path to `modules/protection/native` and `modules/protection/src/main/java`.

**Step 3: Define explicit protection source inputs**

Configure the protected compile/package path to add `modules/protection/src/main/java` and `modules/protection/src/main/resources`. Keep ordinary `main` compilation unaware of this module. Update `protectionTest` so it compiles against the module sources explicitly rather than relying on `sourceSets.main.output` to contain them.

**Step 4: Run focused protection tests**

Run:

```powershell
$env:GRADLE_USER_HOME='D:\dhahdaeiofhuioae'
.\gradlew.bat protectionTest --console=plain
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/build-protection-windows.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/build-protection-wsl.ps1
```

Expected: Java protection tests pass and both bootstrap binaries build from the new module path.

**Step 5: Commit the protection move**

```powershell
git add -- modules/protection build.gradle buildSrc/src/main/java/miku/united_as_one/build/protection/NativeBuildSupport.java scripts/build-protection-windows.ps1 scripts/build-protection-linux.sh scripts/build-protection-wsl.ps1
git commit --only -m "refactor: isolate protection module" -- modules/protection build.gradle buildSrc/src/main/java/miku/united_as_one/build/protection/NativeBuildSupport.java scripts/build-protection-windows.ps1 scripts/build-protection-linux.sh scripts/build-protection-wsl.ps1 src/main/java/miku/united_as_one/core src/main/resources/genius_genesis.protection.mixins.json native/protection
```

### Task 3: Make pure Java the base and isolate native UI

**Files:**
- Move: native UI Java implementations from `src/main/java/miku/united_as_one/genesis/client/spellhud/**` to `modules/native-ui/src/main/java/...`
- Move: native-only GUI Mixins from `src/main/java/miku/united_as_one/genesis/mixin/ironsspellbooks/gui/**` to `modules/native-ui/src/main/java/...`
- Move: `native/src/**` and `native/CMakeLists.txt` to `modules/native-ui/native/**`
- Move/replace: `pure-java/src/main/java/**` into `src/main/java/**`
- Replace: `src/main/resources/genius_genesis.mixins.json` with the pure-Java config
- Remove: `pure-java/src/main/**`
- Modify: `scripts/build-genesis-core.ps1`
- Modify: native compatibility path references in `build.gradle` and tests

**Step 1: Preserve the current native implementation in its module**

Move the current native spell HUD tree, the four native-only GUI Mixin implementations, and `genesis_core` C++ source/config to `modules/native-ui` before overwriting same-name base files.

**Step 2: Promote the pure-Java implementation**

Move every source and resource from `pure-java/src/main` into `src/main`. The pure-Java Mixin config becomes the default base config. Keep common Arcane Anvil and Scroll Forge Mixins in the base.

**Step 3: Configure native UI replacement inputs**

When native UI is enabled, exclude the base spell HUD replacement root and exact pure-Java-only GUI Mixin, then add `modules/native-ui/src/main/java` and its resources. Do not use class-by-class protection exclusions.

**Step 4: Update native build and smoke paths**

Build `genesis_core.dll` from `modules/native-ui/native` and stage it under the fixed final path `miku/united_as_one/genesis/api/spell/eldritch/genesis_core.dll`. Point native compatibility tests and build-policy tests to the new output.

**Step 5: Run the source-boundary and compile checks**

Run:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/tests/verify-edition-source-boundaries.ps1
.\gradlew.bat compileJava -PspellHudEdition=pureJava --console=plain
.\gradlew.bat compileJava -PspellHudEdition=native --console=plain
```

Expected: boundary test and both compile variants pass.

**Step 6: Commit the UI move**

```powershell
git add -- src/main modules/native-ui build.gradle scripts/build-genesis-core.ps1 buildSrc/src/test
git commit --only -m "refactor: make pure Java the base UI" -- src/main pure-java/src/main modules/native-ui native/src native/CMakeLists.txt build.gradle scripts/build-genesis-core.ps1 buildSrc/src/test
```

### Task 4: Compose four isolated release editions

**Files:**
- Modify: `build.gradle`
- Modify: `scripts/build-four-release-editions.ps1`
- Modify: `scripts/build-four-local-editions.ps1`
- Modify: IDEA Gradle run configuration under `.idea/runConfigurations/` if present, or create the repository-supported run configuration

**Step 1: Replace legacy flags with explicit edition selectors**

Use two selectors: UI (`pureJava` or `native`) and protection (`false` or `true`). Validate invalid combinations and derive archive classifiers from these selectors. Protected task inputs must refuse to run unless the protection module is enabled.

**Step 2: Isolate nested builds**

Give each nested edition build its own build directory under `build/editions/<edition>` or force a clean compile/resource path before each invocation. Ensure Reobf sees the complete selected combination exactly once.

**Step 3: Keep stable public task names**

Retain or alias `buildJavaEdition`, `buildDllEdition`, `buildPureJavaProtectedEdition`, and `protectedNativeJar`. Add one formal `buildFourReleaseEditions` entry suitable for IDEA that invokes `scripts/build-four-release-editions.ps1` with the configured Windows and Linux protection builders.

**Step 4: Make the script clean and verify atomically**

The four-version script removes only exact known edition outputs, builds all four, then runs `scripts/verify-jar-editions.ps1 -SkipBuild`. It must fail before printing success if any edition is missing or contaminated.

**Step 5: Run build task discovery**

Run:

```powershell
.\gradlew.bat tasks --group build --console=plain
```

Expected: all four stable tasks and the IDEA-facing aggregate task are listed without configuration errors.

**Step 6: Commit build composition**

```powershell
git add -- build.gradle scripts/build-four-release-editions.ps1 scripts/build-four-local-editions.ps1 .idea/runConfigurations
git commit --only -m "build: compose four isolated editions" -- build.gradle scripts/build-four-release-editions.ps1 scripts/build-four-local-editions.ps1 .idea/runConfigurations
```

### Task 5: Build and verify every final artifact

**Files:**
- Modify: `scripts/verify-jar-editions.ps1` only if a verified final path needs correction
- Output: `build/libs/*.jar` (untracked/generated)
- Output: `D:\dhahdaeiofhuioae\verification\edition-modules/**`

**Step 1: Build all four release JARs**

Run the formal four-release task with the existing Windows and Linux protection builders. Save console output to the D-drive verification directory.

**Step 2: Run the content matrix**

Run:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/verify-jar-editions.ps1 -SkipBuild
```

Expected: all four artifact contracts pass, including absence checks.

**Step 3: Run Java and native verification**

Run the repository test task, protection tests, four `genesis_core` JNI compatibility probes, export checks, Windows/Linux bootstrap probes on Java 17 and 21, and the full protected tamper matrix.

Expected: every required process exits zero; the tamper matrix rejects every modified artifact.

**Step 4: Record immutable evidence**

Write SHA-256, size, ZIP entry count, selected native paths, and test result summaries for each JAR to `D:\dhahdaeiofhuioae\verification\edition-modules\artifact-report.txt`.

### Task 6: Run all four JARs in the production Forge client

**Files:**
- Create: `scripts/test-four-production-clients.ps1`
- Runtime instance: `D:\mc\.minecraft\versions\1.20.1-Forge_47.4.16`
- Output: `D:\dhahdaeiofhuioae\verification\production-client/**`

**Step 1: Discover the existing launch method without changing the instance**

Read the version JSON, launcher metadata, current `mods` listing, and latest logs. Resolve the Java executable and launch command already used by this instance. Store no generated data on C.

**Step 2: Implement a reversible production test harness**

Back up only existing Genesis JARs to a uniquely named D-drive directory. For each edition, copy exactly one Genesis JAR into `mods`, launch Forge 47.4.16, wait for the title-screen-ready log marker or a bounded timeout, and archive `latest.log`, debug log, crash report delta, exit code, and elapsed time. Stop each successful client cleanly before testing the next edition.

**Step 3: Define failure criteria**

Fail an edition on nonzero process exit, crash report creation, Mixin apply errors, transformation-service errors, missing native libraries, linkage errors, resource decode errors, or failure to reach the title screen. The native UI editions run only on Windows; both pure-Java UI editions also retain Linux build/probe coverage from Task 5.

**Step 4: Restore the instance unconditionally**

Use `finally` to remove only the four exact test JAR names and restore the backed-up Genesis JARs. Verify the final `mods` Genesis listing matches the initial listing byte-for-byte.

**Step 5: Execute all four production launches**

Run:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/test-four-production-clients.ps1
```

Expected: four independent PASS records and a successful restoration record under the D-drive verification directory.

### Task 7: Final cleanup and review

**Files:**
- Modify: `.gitignore` if new generated module paths require it
- Modify: documentation only where build commands changed

**Step 1: Remove obsolete generated paths safely**

Delete only verified build/cache directories left inside the repository, such as legacy `native/build-*` directories, after resolving each target under the repository. Keep source, final `build/libs` deliverables, and D-drive verification evidence.

**Step 2: Run the complete verification gate again**

Run source-boundary checks, Gradle tests, the four-JAR matrix, SHA-256 report generation, and inspect all four production logs for fatal markers.

**Step 3: Review scope and placeholders**

Run:

```powershell
git diff --check
rg -n "TODO|TBD|placeholder|coming soon|not implemented" build.gradle modules scripts docs/superpowers/specs docs/superpowers/plans/2026-09-13-edition-module-separation.md
git status --short --branch
```

Expected: no accidental placeholder text, no whitespace errors, and the two pre-existing unrelated staged changes remain untouched.

**Step 4: Commit only remaining implementation files**

Stage explicit paths and use `git commit --only`; never use `git add -A` or a broad commit that could include the user's staged files.

**Step 5: Report final artifacts and limitations**

Provide absolute clickable paths for all four JARs, the artifact report, and production logs. State the verified platform matrix and retain the explicit limitation that native UI has no Linux `genesis_core.so` in this scope.
