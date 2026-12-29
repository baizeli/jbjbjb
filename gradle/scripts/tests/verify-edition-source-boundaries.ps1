$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..\..\..')).Path

$legacyRoots = @(
    'modules\native-ui', 'src\main\java\miku\united_as_one\core',
    'native\protection',
    'pure-java\src\main'
)
$requiredRoots = @(
    'gradle\protection\src\main\java\miku\united_as_one\core',
    'gradle\protection\src\main\resources',
    'gradle\protection\native',
    'src\main\java\miku\united_as_one\genesis\client\spellhud',
    'src\main\java\miku\united_as_one\genesis\client\spellhud\nativebridge\PureJavaSpellCardEngine.java'
)
$errors = [System.Collections.Generic.List[string]]::new()

foreach ($relative in $legacyRoots) {
    $legacyPath = Join-Path $projectRoot $relative
    if ((Test-Path -LiteralPath $legacyPath) -and
            @(Get-ChildItem -LiteralPath $legacyPath -Recurse -File -Force).Count -ne 0) {
        $errors.Add("Legacy mixed source root still exists: $relative")
    }
}
foreach ($relative in $requiredRoots) {
    if (-not (Test-Path -LiteralPath (Join-Path $projectRoot $relative))) {
        $errors.Add("Edition module source root is missing: $relative")
    }
}

$baseJava = Join-Path $projectRoot 'src\main\java'
if (Test-Path -LiteralPath $baseJava) {
    $forbiddenImports = Get-ChildItem -LiteralPath $baseJava -Recurse -File -Filter '*.java' |
        Select-String -Pattern '^\s*import\s+miku\.united_as_one\.core\.|NativeLibraryLoader|NativeFrameBuffer|NativeFrameView'
    foreach ($match in $forbiddenImports) {
        $relative = $match.Path.Substring($projectRoot.Length).TrimStart('\')
        $errors.Add("Base source references an edition module at ${relative}:$($match.LineNumber)")
    }
}

if ($errors.Count -ne 0) {
    throw ($errors -join [Environment]::NewLine)
}

Write-Host 'Edition source boundaries passed.'
