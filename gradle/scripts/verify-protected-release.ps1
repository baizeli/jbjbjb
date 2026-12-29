param(
    [Parameter(Mandatory=$true)][string]$Archive,
    [switch]$AllowProbe,
    [switch]$ReuseMinecraftArtifacts
)
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$Archive = (Resolve-Path -LiteralPath $Archive).Path
$reportDirectory = Join-Path $projectRoot 'build/reports/protection/acceptance'
New-Item -ItemType Directory -Path $reportDirectory -Force | Out-Null
$env:GRADLE_USER_HOME = 'E:\GenesisDeps\gradle'
$env:TEMP = 'E:\GenesisDeps\tmp'
$env:TMP = $env:TEMP
New-Item -ItemType Directory -Path $env:TEMP -Force | Out-Null
$gradleArgs = @('compileProtectionRuntimeProbe', 'verifyProtectedArchive', 'verifyProtectedTamperMatrix',
    "-PprotectedArchive=$Archive", '--console=plain')
if ($AllowProbe) { $gradleArgs += '-PprotectionAllowProbe=true' }
if ($ReuseMinecraftArtifacts) { $gradleArgs += @('-x', 'createMinecraftArtifacts') }
Push-Location $projectRoot
try {
    & .\gradlew.bat @gradleArgs
    if ($LASTEXITCODE -ne 0) { throw 'Static archive verification failed.' }
    foreach ($major in @(17, 21)) {
        $jdk = [Environment]::GetEnvironmentVariable("GENESIS_JAVA${major}_HOME")
        if (-not $jdk -or -not (Test-Path -LiteralPath (Join-Path $jdk 'bin/java.exe'))) {
            throw "Set GENESIS_JAVA${major}_HOME to a Windows x86-64 JDK $major."
        }
        $java = Join-Path $jdk 'bin/java.exe'
        $savedErrorPreference = $ErrorActionPreference
        $ErrorActionPreference = 'Continue'
        $settings = & $java -XshowSettings:properties -version 2>&1 | Out-String
        $versionExit = $LASTEXITCODE
        $ErrorActionPreference = $savedErrorPreference
        if ($versionExit -ne 0) { throw "Cannot run JDK $major." }
        if ($settings -notmatch "java.specification.version\s*=\s*$major(\s|$)" -or
            $settings -notmatch 'os.arch\s*=\s*(amd64|x86_64)') { throw "Incorrect JDK $major installation." }
        & $java "-Djava.io.tmpdir=$env:TEMP" -Xverify:all -cp (Join-Path $projectRoot 'build/protection/runtime-probe-classes') `
            ProtectedArtifactNativeProbe $Archive (Join-Path $reportDirectory "native-windows-java$major.properties")
        if ($LASTEXITCODE -ne 0) { throw "Native verification failed on Java $major." }
    }
    Write-Host 'Static checks and Windows Native Java 17/21 checks passed. Forge, Linux and performance acceptance are separate gates.'
} finally { Pop-Location }
