param(
    [Parameter(Mandatory)][ValidateSet('spmovesets', 'shine')][string] $Mod,
    [switch] $SpmVisualOnly,
    [switch] $SpmDistant,
    [string] $CaptureRoot = 'F:/Minecraft/Auditoria VFX'
)

$ErrorActionPreference = 'Stop'
$fabric = $Mod -eq 'shine'
if ($SpmDistant) { $SpmVisualOnly = $true }
if ($fabric -and $SpmVisualOnly) { throw 'A rodada visual separada é específica do SPMovesets.' }
$name = if ($fabric) { 'shine-fabric-26.2' } else { 'spmovesets-forge-1.20.1' }
$run = Join-Path $PSScriptRoot "$name/run/client"
$log = Get-Content -LiteralPath (Join-Path $run 'console.txt')
$prefix = if ($fabric) { 'SHINE AUDIT' } else { 'SPM AUDIT' }
$lines = @($log | Select-String -SimpleMatch $prefix | ForEach-Object {
    $_.Line.Substring($_.Line.IndexOf($prefix, [StringComparison]::Ordinal))
})
$lines
if ($lines -notcontains "$prefix PASS suite") {
    throw "A suíte $name não chegou ao ponto de conclusão."
}
$captureFolder = if ($fabric) { 'Shine/Fabric-26.2' }
    elseif ($SpmDistant) { 'SPMovesets/distante' }
    else { 'SPMovesets/primeira-pessoa' }
$capturePath = Join-Path $CaptureRoot $captureFolder
$shots = Get-ChildItem -LiteralPath $capturePath -File -Filter '*.png'

function Measure-FrameDelta([string] $Reference, [string] $Frame) {
    $before = [Drawing.Bitmap]::new($Reference)
    try {
        $after = [Drawing.Bitmap]::new($Frame)
        try {
            if ($before.Size -ne $after.Size) { throw "Dimensões diferentes em $Frame" }
            $changed = $samples = 0
            for ($y = [int]($before.Height * 0.1); $y -lt $before.Height * 0.72; $y += 3) {
                for ($x = [int]($before.Width * 0.2); $x -lt $before.Width * 0.85; $x += 3) {
                    $a = $before.GetPixel($x, $y)
                    $b = $after.GetPixel($x, $y)
                    $samples++
                    if (([math]::Abs($a.R - $b.R) + [math]::Abs($a.G - $b.G) + [math]::Abs($a.B - $b.B)) -gt 24) {
                        $changed++
                    }
                }
            }
            "$changed/$samples"
        } finally { $after.Dispose() }
    } finally { $before.Dispose() }
}

if ($fabric) {
    foreach ($check in 'bloom ligado/desligado','chuva leve iniciou','dimensões Overworld') {
        if (!($lines | Select-String -SimpleMatch "$prefix PASS $check")) {
            throw "Evidência ausente para $check"
        }
    }
    if ($shots.Count -lt 10 -or !($lines | Select-String -SimpleMatch 'SHINE AUDIT OBS olhos de Enderman')) {
        throw 'O roteiro do Shine precisa das dez capturas, incluindo os olhos do Enderman.'
    }
    Add-Type -AssemblyName System.Drawing.Common
    $offFile = $shots | Where-Object Name -Like '*_01-bloom-off.png' | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    $onFile = $shots | Where-Object Name -Like '*_02-bloom-on.png' | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    $off = [Drawing.Bitmap]::new($offFile.FullName)
    $on = [Drawing.Bitmap]::new($onFile.FullName)
    try {
        if ($off.Size -ne $on.Size) { throw 'O par de bloom foi registrado em tamanhos diferentes.' }
        $regions = @(
            @{name='painel'; x0=390; x1=470; y0=180; y1=260},
            @{name='fonte-esquerda'; x0=230; x1=315; y0=170; y1=275},
            @{name='fonte-direita'; x0=535; x1=623; y0=170; y1=275}
        )
        foreach ($region in $regions) {
            $hits = $samples = 0
            for ($y = [int]($region.y0 * $off.Height / 480); $y -lt $region.y1 * $off.Height / 480; $y++) {
                for ($x = [int]($region.x0 * $off.Width / 854); $x -lt $region.x1 * $off.Width / 854; $x++) {
                    $a = $off.GetPixel($x, $y)
                    $b = $on.GetPixel($x, $y)
                    if (([int]$b.R + $b.G + $b.B - [int]$a.R - $a.G - $a.B) -gt 15) { $hits++ }
                    $samples++
                }
            }
            "SHINE AUDIT OBS bloom $($region.name) pixels com aumento acima de 15 $hits/$samples"
        }
    } finally { $off.Dispose(); $on.Dispose() }
} else {
    $result = @($lines | Select-String 'SPM AUDIT GAMETEST RESULT (\d+)/(\d+)')
    if ($result.Count -ne 1) { throw 'Totais do GameTest do Forge ausentes.' }
    $checks = $result[0].Matches[0]
    $cases = @($lines | Select-String 'SPM AUDIT GAMETEST (PASS|FAIL) ')
    if ([int]$checks.Groups[2].Value -ne $cases.Count) { throw 'A contagem de casos Forge está incompleta.' }
    if ($SpmVisualOnly) {
        $client = if ($SpmDistant) { 'client-distant' } else { 'client-visual' }
        $run = Join-Path $PSScriptRoot "$name/run/$client"
        $visual = @(Get-Content -LiteralPath (Join-Path $run 'console.txt') |
            Select-String -SimpleMatch $prefix | ForEach-Object { $_.Line })
        if ($visual -notcontains "$prefix PASS suite") { throw 'A rodada de capturas separada está incompleta.' }
        $visual
    } else {
        $visual = $lines
    }
    if ($SpmDistant -and !($visual | Select-String -SimpleMatch 'SPM AUDIT CAMERA distant')) {
        throw 'A câmera distante não foi confirmada.'
    }
    $manifest = @($visual | Select-String 'SPM AUDIT VISUAL cases=(\d+) ')
    $trials = @($visual | Select-String 'SPM AUDIT CAST ([a-z]+-ab[0-9]+) ' |
        ForEach-Object { $_.Matches[0].Groups[1].Value } | Sort-Object -Unique)
    if ($manifest.Count -ne 1 -or [int]$manifest[0].Matches[0].Groups[1].Value -ne $trials.Count) {
        throw 'Os casos de captura não correspondem à declaração da sonda.'
    }
    Add-Type -AssemblyName System.Drawing.Common
    $energyUsed = 0
    foreach ($trial in $trials) {
        $fruit = ($trial -split '-')[0].ToUpperInvariant()
        $energy = @($visual | Select-String "$prefix ENERGY $trial before=([0-9.]+) minimum=([0-9.]+)")
        if (!($visual | Select-String -SimpleMatch "$prefix FIXTURE $trial identidade=$fruit") -or $energy.Count -ne 1) {
            throw "O cliente não confirmou a fruta e a energia de $trial"
        }
        $values = $energy[0].Matches[0].Groups
        if ([float]$values[1].Value -gt [float]$values[2].Value) { $energyUsed++ }
        $sample = @($shots | Where-Object Name -Like "$trial-*.png" | Sort-Object Name)
        if (@($visual | Select-String -SimpleMatch "$prefix FRAME $trial-").Count -ne 16 -or $sample.Count -ne 16) {
            throw "A cena $trial não tem os 16 quadros registrados."
        }
        $measurements = foreach ($index in 4,6,9,15) {
            Measure-FrameDelta $sample[0].FullName $sample[$index].FullName
        }
        "SPM AUDIT OBS $trial pixels centrais alterados durante entrada e depois da soltura $($measurements -join ' ')"
    }
    "SPM AUDIT OBS cases=$($trials.Count) com redução de energia=$energyUsed"
}
"Capturas PNG encontradas: $($shots.Count)"
