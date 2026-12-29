param(
    [Parameter(Mandatory=$true)][string]$KeyHeader,
    [Parameter(Mandatory=$true)][string]$WorkDirectory,
    [Parameter(Mandatory=$true)][string]$OutputDirectory
)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$Configuration = 'Release'
$nativeSource = Join-Path $projectRoot 'gradle/protection/native'
$nativeBuild = [IO.Path]::GetFullPath($WorkDirectory)
$KeyHeader = (Resolve-Path -LiteralPath $KeyHeader).Path
$OutputDirectory = [IO.Path]::GetFullPath($OutputDirectory)
if (-not (Test-Path -LiteralPath $KeyHeader -PathType Leaf)) { throw 'Generated key header is missing.' }
New-Item -ItemType Directory -Path $nativeBuild,$OutputDirectory -Force | Out-Null

if (-not $env:JAVA_HOME -or -not (Test-Path (Join-Path $env:JAVA_HOME 'include/jni.h'))) {
    throw 'JAVA_HOME must point to a JDK 17 installation containing include/jni.h.'
}
$env:JAVA_HOME = $env:JAVA_HOME.Replace('\', '/')

$vsRoots = @(@(
    $env:GENESIS_VS_ROOT,
    'D:\c++',
    "$env:ProgramFiles\Microsoft Visual Studio\2022\Community",
    "$env:ProgramFiles\Microsoft Visual Studio\2022\Professional",
    "$env:ProgramFiles\Microsoft Visual Studio\2022\Enterprise",
    "$env:ProgramFiles\Microsoft Visual Studio\2022\BuildTools"
) | Where-Object { $_ -and (Test-Path (Join-Path $_ 'Common7/Tools/VsDevCmd.bat')) })

if (-not $vsRoots) {
    throw 'MSVC was not found. Install the VS 2022 C++ build tools or set GENESIS_VS_ROOT.'
}

$vsRoot = $vsRoots[0]
$vsDevCmd = Join-Path $vsRoot 'Common7/Tools/VsDevCmd.bat'
$environmentLines = & $env:ComSpec /d /s /c "`"$vsDevCmd`" -arch=x64 -host_arch=x64 >nul && set"
if ($LASTEXITCODE -ne 0) {
    throw "Failed to initialize the MSVC environment from $vsDevCmd"
}
foreach ($line in $environmentLines) {
    $separator = $line.IndexOf('=')
    if ($separator -gt 0) {
        [Environment]::SetEnvironmentVariable(
                $line.Substring(0, $separator), $line.Substring($separator + 1), 'Process')
    }
}

$programFilesX86 = [Environment]::GetFolderPath('ProgramFilesX86')
$sdkRoots = @(@(
    $env:GENESIS_WINDOWS_SDK_ROOT,
    'D:\dll\c',
    (Join-Path $programFilesX86 'Windows Kits/10')
) | Where-Object { $_ -and (Test-Path (Join-Path $_ 'Include')) })
if (-not $sdkRoots) {
    throw 'Windows SDK was not found. Install it or set GENESIS_WINDOWS_SDK_ROOT.'
}
$sdkRoot = $sdkRoots[0]
$sdkVersionDirectory = Get-ChildItem (Join-Path $sdkRoot 'Include') -Directory |
        Where-Object {
            (Test-Path (Join-Path $_.FullName 'ucrt')) -and
            (Test-Path (Join-Path $_.FullName 'shared')) -and
            (Test-Path (Join-Path $_.FullName 'um'))
        } | Sort-Object Name -Descending | Select-Object -First 1
if (-not $sdkVersionDirectory) {
    throw "No complete x64 Windows SDK was found below $sdkRoot"
}
$sdkVersion = $sdkVersionDirectory.Name
$sdkBin = Join-Path $sdkRoot "bin/$sdkVersion/x64"
$sdkLibCandidates = @(
    $env:GENESIS_WINDOWS_SDK_LIB_ROOT,
    (Join-Path $sdkRoot "Lib/$sdkVersion"),
    (Join-Path $sdkRoot "lib/$sdkVersion"),
    (Join-Path (Split-Path -Parent $sdkRoot) 'bll/c')
) | Where-Object {
    $_ -and (Test-Path (Join-Path $_ 'ucrt/x64/ucrt.lib')) -and
    (Test-Path (Join-Path $_ 'um/x64/kernel32.lib'))
} | Select-Object -First 1
if (-not $sdkLibCandidates) {
    throw 'Windows SDK x64 libraries were not found. Set GENESIS_WINDOWS_SDK_LIB_ROOT.'
}
$sdkLib = $sdkLibCandidates
$requiredSdkFiles = @(
    (Join-Path $sdkBin 'rc.exe'),
    (Join-Path $sdkBin 'mt.exe'),
    (Join-Path $sdkLib 'ucrt/x64/ucrt.lib'),
    (Join-Path $sdkLib 'um/x64/kernel32.lib')
)
foreach ($requiredFile in $requiredSdkFiles) {
    if (-not (Test-Path $requiredFile)) { throw "Incomplete Windows SDK: missing $requiredFile" }
}
$sdkIncludes = @('ucrt', 'shared', 'um', 'winrt') |
        ForEach-Object { Join-Path $sdkVersionDirectory.FullName $_ }
$env:INCLUDE = ((@($env:INCLUDE) + $sdkIncludes) -join ';').Trim(';')
$env:LIB = ((@($env:LIB) + @((Join-Path $sdkLib 'ucrt/x64'),
        (Join-Path $sdkLib 'um/x64'))) -join ';').Trim(';')
$env:PATH = "$sdkBin;$env:PATH"

$cmakeCandidates = @(@(
    (Get-Command cmake.exe -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Source -First 1),
    (Join-Path $vsRoot 'Common7/IDE/CommonExtensions/Microsoft/CMake/CMake/bin/cmake.exe')
) | Where-Object { $_ -and (Test-Path $_) })
$ninjaCandidates = @(@(
    (Get-Command ninja.exe -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Source -First 1),
    (Join-Path $vsRoot 'Common7/IDE/CommonExtensions/Microsoft/CMake/Ninja/ninja.exe')
) | Where-Object { $_ -and (Test-Path $_) })

if (-not $cmakeCandidates -or -not $ninjaCandidates) {
    throw 'CMake or Ninja was not found in PATH or the Visual Studio installation.'
}

$cmake = $cmakeCandidates[0]
$ninja = $ninjaCandidates[0]
$rcCompiler = (Join-Path $sdkBin 'rc.exe').Replace('\', '/')
$mtCompiler = (Join-Path $sdkBin 'mt.exe').Replace('\', '/')
& $cmake -S $nativeSource -B $nativeBuild -G Ninja `
        "-DCMAKE_MAKE_PROGRAM=$ninja" `
        "-DCMAKE_BUILD_TYPE=$Configuration" `
        "-DCMAKE_RC_COMPILER=$rcCompiler" `
        "-DCMAKE_MT=$mtCompiler" `
        "-DJAVA_HOME=$env:JAVA_HOME" `
        "-DGENESIS_PROTECTION_KEY_HEADER=$KeyHeader"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

& $cmake --build $nativeBuild --config $Configuration
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$ctest = Join-Path (Split-Path -Parent $cmake) 'ctest.exe'
& $ctest --test-dir $nativeBuild --output-on-failure -C Release
if ($LASTEXITCODE -ne 0) { throw 'Native cryptographic tests failed.' }
$dll = Join-Path $nativeBuild 'genesis_bootstrap.dll'
if (-not (Test-Path -LiteralPath $dll)) { throw 'Native build did not produce the protection DLL.' }
Copy-Item -LiteralPath $dll -Destination (Join-Path $OutputDirectory 'genesis_bootstrap.dll') -Force
$probeClasses = Join-Path $nativeBuild 'selftest-classes'
New-Item -ItemType Directory -Path $probeClasses -Force | Out-Null
& "$env:JAVA_HOME/bin/javac.exe" -proc:none --release 17 -encoding UTF-8 -d $probeClasses `
    (Join-Path $projectRoot 'gradle/protection/src/main/java/miku/united_as_one/core/protection/NativeClassDecryptor.java') `
    (Join-Path $projectRoot 'gradle/scripts/tests/NativeBuildSelfTest.java')
if ($LASTEXITCODE -ne 0) { throw 'JNI self-test compilation failed.' }
& "$env:JAVA_HOME/bin/java.exe" -Xverify:all -cp $probeClasses NativeBuildSelfTest `
    (Join-Path $OutputDirectory 'genesis_bootstrap.dll') `
    (Join-Path (Split-Path -Parent $KeyHeader) 'selftest.properties') `
    (Join-Path $OutputDirectory 'verification.properties')
if ($LASTEXITCODE -ne 0) { throw 'Actual JNI library self-test failed.' }
Write-Host 'Protection DLL built; AES-GCM tests passed.'
