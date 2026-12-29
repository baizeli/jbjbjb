param(
    [Parameter(Mandatory=$true)][string]$Session,
    [string]$Dumpbin
)
$ErrorActionPreference = 'Stop'
$sessionPath = (Resolve-Path -LiteralPath $Session).Path
$request = Get-Content -LiteralPath (Join-Path $sessionPath 'request.properties') -Raw
$bootstrap = Join-Path $sessionPath 'output/windows/genesis_bootstrap.dll'
if (-not (Test-Path -LiteralPath $bootstrap -PathType Leaf)) { throw 'Missing VMProtect genesis_bootstrap.dll output.' }
if ($request -notmatch '(?m)^edition=pure-java-protected\s*$') { throw 'Expected Java HUD session.' }
Write-Host 'Manual VMProtect output files are present; finalize task performs PE, BuildId, signature, and byte equality checks.'
