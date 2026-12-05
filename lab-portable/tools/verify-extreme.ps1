param([string] $ClientRun = (Join-Path $PSScriptRoot '../run/extreme-client'))

$ErrorActionPreference = 'Stop'
$rawLog = Get-Content -LiteralPath (Join-Path $ClientRun 'logs/latest.log')
$failures = $rawLog | Select-String -Pattern 'EXTREME FAIL|Eclipse bloom is unavailable|OpenGL error'
if ($failures) { throw ($failures.Line -join [Environment]::NewLine) }
$checks = @(
    'exact frame additive bloom',
    'Fabulous third person',
    'occlusion',
    'minimal',
    'stress OFF',
    'stress EMISSIVE',
    '24 casts and 24 duplicates',
    'stress BLOOM',
    'resource reload released',
    'resource reload rebuilt',
    'dimension change',
    'reconnect clean',
    'cast after reconnect',
    'Fabulous daylight',
    'expired effect',
    'suite'
)
foreach ($check in $checks) {
    if (-not ($rawLog | Select-String -SimpleMatch "EXTREME PASS $check")) {
        throw "A suíte não confirmou $check"
    }
}
foreach ($name in 'emissive','bloom','third-person','stress','daylight') {
    $image = Join-Path $ClientRun "screenshots/eclipse-$name.png"
    if ((Get-Item -LiteralPath $image).Length -lt 1024) { throw "Captura vazia $image" }
}
$rawLog | Select-String -SimpleMatch 'EXTREME PASS' | ForEach-Object { $_.Line -replace '^.*EXTREME PASS ', '' }
