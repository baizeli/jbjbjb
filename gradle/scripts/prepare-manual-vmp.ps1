param([Parameter(Mandatory=$true)][string]$Archive, [switch]$AllowProbe)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$archivePath = (Resolve-Path -LiteralPath $Archive).Path
$arguments = @('prepareProtectedVmpInput', "-PvmpArchive=$archivePath", '--console=plain')
if ($AllowProbe) { $arguments += '-PvmpAllowProbe=true' }
Push-Location $root
try {
    & .\gradlew.bat @arguments
    if ($LASTEXITCODE -ne 0) { throw 'VMProtect input preparation failed.' }
} finally { Pop-Location }
