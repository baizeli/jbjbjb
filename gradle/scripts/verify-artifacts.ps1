[CmdletBinding()]
param(
    [Parameter(Mandatory=$true)][string]$LibJar,
    [Parameter(Mandatory=$true)][string]$ModJar
)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem
function Read-ZipText($Zip, [string]$Name) {
    $entry = $Zip.GetEntry($Name)
    if (-not $entry) { throw "Missing archive entry: $Name" }
    $reader = New-Object System.IO.StreamReader($entry.Open())
    try { return $reader.ReadToEnd() } finally { $reader.Dispose() }
}
$lib = [IO.Compression.ZipFile]::OpenRead((Resolve-Path -LiteralPath $LibJar).Path)
$mod = [IO.Compression.ZipFile]::OpenRead((Resolve-Path -LiteralPath $ModJar).Path)
try {
    $libToml = Read-ZipText $lib 'META-INF/mods.toml'
    $modToml = Read-ZipText $mod 'META-INF/mods.toml'
    if ($libToml -notmatch 'modId\s*=\s*"genesis_api"') { throw 'Library mod ID is incorrect.' }
    if ($modToml -notmatch 'modId\s*=\s*"genius_genesis"') { throw 'Main mod ID is incorrect.' }
    if ($libToml -match '\$\{' -or $modToml -match '\$\{') { throw 'Unexpanded mod metadata.' }
    foreach ($name in @('genesis_api.mixins.json', 'genesis_api.core.mixins.json', 'genesis_api.refmap.json')) {
        $null = Read-ZipText $lib $name
    }
    $null = Read-ZipText $mod 'genius_genesis.mixins.json'
    $null = Read-ZipText $mod 'genius_genesis.refmap.json'
    $metadata = (Read-ZipText $mod 'META-INF/jarjar/metadata.json') | ConvertFrom-Json
    if (($metadata | ConvertTo-Json -Depth 15) -match 'vzling' -or $mod.Entries.FullName -match 'vzling|example_mob') {
        throw 'VzlingLib or its example mob has been reintroduced.'
    }
    if ($mod.Entries.FullName -like 'assets/genius_genesis/patchouli_books.disabled/*') {
        throw 'Disabled Patchouli drafts found in the release JAR.'
    }
    $embedded = @($metadata.jars | Where-Object { $_.identifier.artifact -in @('GenesisLib', 'genesis_api') })
    if ($embedded.Count -ne 1) { throw 'Expected exactly one embedded GenesisLib in JarJar metadata.' }
    $entry = $mod.GetEntry($embedded[0].path)
    if (-not $entry) { throw 'Embedded GenesisLib is missing.' }
    $stream = $entry.Open()
    $sha = [Security.Cryptography.SHA256]::Create()
    try { $embeddedHash = ([BitConverter]::ToString($sha.ComputeHash($stream))).Replace('-', '') }
    finally { $stream.Dispose(); $sha.Dispose() }
    $fileStream = [IO.File]::OpenRead((Resolve-Path -LiteralPath $LibJar).Path)
    $fileSha = [Security.Cryptography.SHA256]::Create()
    try { $standaloneHash = ([BitConverter]::ToString($fileSha.ComputeHash($fileStream))).Replace('-', '') }
    finally { $fileStream.Dispose(); $fileSha.Dispose() }
    if ($embeddedHash -ne $standaloneHash) {
        throw 'Embedded GenesisLib differs from the standalone production jar.'
    }
    if ($mod.GetEntry('miku/united_as_one/genesis/LocalHudSmoke.class')) {
        throw 'Temporary client smoke test found in distribution.'
    }
    if (!$mod.GetEntry('miku/united_as_one/genesis/client/spellhud/animation/SpellCardEngine.class')) {
        throw 'Missing Java spell card engine.'
    }
    if (@($mod.Entries | Where-Object { $_.FullName -match '\.(dll|so|dylib|ggc)$' }).Count -gt 0) {
        throw 'Unexpected native/protected files in pure Java output.'
    }
    Write-Host 'Verified mod IDs, expanded metadata, Mixins, refmaps, JarJar metadata, and identical Lib bytes.'
} finally { $lib.Dispose(); $mod.Dispose() }
