param(
    [Parameter(Mandatory=$true)][string]$Session,
    [string]$SigningKey
)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$arguments = @('finalizeProtectedVmpJar', "-PvmpSession=$Session", '--console=plain')
if ($SigningKey) { $arguments += "-PprotectionSigningKey=$((Resolve-Path -LiteralPath $SigningKey).Path)" }
Push-Location $root
try {
    & .\gradlew.bat @arguments
    if ($LASTEXITCODE -ne 0) { throw 'VMProtect finalization failed.' }
} finally { Pop-Location }
