param(
    [Parameter(Mandatory = $true)][string]$EndingLibraryJar,
    [Parameter(Mandatory = $true)][string]$LibrariesDirectory
)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$testOutput = Join-Path $projectRoot 'build/manual-clock-compat'
$dependencies = @((Resolve-Path -LiteralPath $EndingLibraryJar).Path)
foreach ($library in @('org/ow2/asm/asm', 'org/ow2/asm/asm-tree',
        'org/apache/logging/log4j/log4j-api', 'org/apache/logging/log4j/log4j-core',
        'cpw/mods/modlauncher', 'net/minecraftforge/forge', 'net/minecraftforge/fmlloader',
        'com/mojang/datafixerupper', 'com/google/guava/guava')) {
    $candidate = Get-ChildItem -LiteralPath (Join-Path $LibrariesDirectory $library) -Recurse -File -Filter '*.jar' |
        Where-Object { $_.Name -notmatch 'sources|javadoc|installer|userdev' } |
        Sort-Object FullName -Descending | Select-Object -First 1
    if (-not $candidate) { throw "Missing test dependency: $library" }
    $dependencies += $candidate.FullName
}
$classpath = $dependencies -join ';'
& (Join-Path $env:JAVA_HOME 'bin/javac.exe') -encoding UTF-8 -cp $classpath -d $testOutput `
    (Join-Path $PSScriptRoot 'tests/SpellHudClockCompatibilityTest.java')
if ($LASTEXITCODE -ne 0) { throw 'Clock compatibility test compilation failed' }

$failures = 0
foreach ($edition in @('genius_genesis-1.20.1-forge-2.0-pure-java.jar')) {
    & (Join-Path $env:JAVA_HOME 'bin/java.exe') `
        '-DLog4jContextSelector=org.apache.logging.log4j.core.selector.ClassLoaderContextSelector' `
        -cp "$testOutput;$classpath" SpellHudClockCompatibilityTest `
        (Join-Path $projectRoot "build/libs/$edition") $EndingLibraryJar
    if ($LASTEXITCODE -ne 0) { $failures++ }
}
if ($failures) { throw "Clock compatibility failed for $failures edition(s)" }
