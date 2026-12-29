param([switch]$Full, [switch]$ServerOnly, [switch]$ReuseMinecraftArtifacts)
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$gradleArgs = @('-PprotectionBuildInput=true','compileProtectionRuntimeProbe', 'prepareProtectedProbeServerRun', 'stageProtectedProbeServer', '--console=plain')
if (-not $ServerOnly) { $gradleArgs += @('prepareProtectedProbeClientRun', 'stageProtectedProbeClient') }
if ($Full) { $gradleArgs += '-PprotectionFullProbe=true' }
if ($ReuseMinecraftArtifacts) { $gradleArgs += @('-x', 'createMinecraftArtifacts') }
Push-Location $projectRoot
try {
    & .\gradlew.bat @gradleArgs
    if ($LASTEXITCODE -ne 0) { throw 'Cannot stage protected Forge probes.' }
    $sides = if ($ServerOnly) { @('server') } else { @('server', 'client') }
    foreach ($major in @(17, 21)) {
        $jdk = [Environment]::GetEnvironmentVariable("GENESIS_JAVA${major}_HOME")
        if (-not $jdk) { throw "Set GENESIS_JAVA${major}_HOME first." }
        foreach ($side in $sides) {
            $runName = if ($side -eq 'client') { 'protectedProbeClient' } else { 'protectedProbeServer' }
            & (Join-Path $jdk 'bin/java.exe') -cp 'build/protection/runtime-probe-classes' ForgeRuntimeProbe $jdk `
                (Join-Path $projectRoot "build/moddev/${runName}RunVmArgs.txt") `
                (Join-Path $projectRoot "build/moddev/${runName}RunProgramArgs.txt") `
                (Join-Path $projectRoot "build/protection/forge-flat-$side") `
                (Join-Path $projectRoot "build/reports/protection/acceptance/forge-windows-java$major-$side.log") $side
            if ($LASTEXITCODE -ne 0) { throw "Forge $side probe failed on Java $major." }
        }
    }
    Write-Host 'Named-bytecode userdev probes passed; the production reobfuscated JAR still needs production Forge acceptance.'
} finally { Pop-Location }
