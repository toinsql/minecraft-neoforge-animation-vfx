param([Parameter(Mandatory)][string] $Captures, [switch] $MissSecond)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing.Common
$folder = Join-Path $Captures 'primeira-pessoa'
$assets = Join-Path $PSScriptRoot '../src/main/resources/assets/vfxlab/textures/hud'
$glyphs = [Drawing.Bitmap]::new((Join-Path $assets 'storm_marks.png'))
$panel = [Drawing.Bitmap]::new((Join-Path $assets 'storm_panel_pixels.png'))
$progress = [Drawing.Bitmap]::new((Join-Path $assets 'storm_progress.png'))
$pulse = [Drawing.Bitmap]::new((Join-Path $assets 'storm_slot_pulse.png'))
$centerX = 426
$top = 336
$beat = 12, 26, 40
$offset = -23, 0, 23
$matched = 0
$flashes = 0
$clear = 0

try {
    foreach ($frame in Get-ChildItem -LiteralPath $folder -File -Filter '*.png') {
        if ($frame.BaseName -notmatch '^(\d{3})(?:-p(25|50|75))?$') { throw "Quadro com nome inválido: $frame" }
        $tick = [int]$Matches[1]
        $age = $tick + [int]$Matches[2] / 100.0
        $phase = if ($tick -ge 58) { 2 } elseif ($tick -ge 44) { 1 } else { 0 }
        $filled = [int][Math]::Min(61, [Math]::Floor($age * 61 / 58))
        $bitmap = [Drawing.Bitmap]::new($frame.FullName)
        try {
            $rim = $bitmap.GetPixel($centerX - 77, $top + 31).ToArgb()
            if ($tick -gt 76) {
                if ($rim -eq $panel.GetPixel(9, 79).ToArgb() -and
                    $bitmap.GetPixel($centerX - 45, $top + 27).ToArgb() -eq $glyphs.GetPixel(13, 4).ToArgb()) {
                    throw "O HUD ficou na tela após a dissipação em $($frame.Name)."
                }
                $clear++
                continue
            }
            if ($rim -ne $panel.GetPixel(9, 15 + 32 * $phase).ToArgb()) {
                throw "A moldura não corresponde à fase em $($frame.Name)."
            }
            for ($bar = 0; $bar -lt 61; $bar++) {
                $expected = if ($bar -lt $filled) { $progress.GetPixel($bar, 1 + 3 * $phase) }
                            else { $panel.GetPixel(18 + $bar, 26 + 32 * $phase) }
                if ($bitmap.GetPixel($centerX - 59 + 2 * $bar, $top + 53).ToArgb() -ne $expected.ToArgb()) {
                    throw "O progresso ou o UV da barra está incorreto em $($frame.Name), no texel $bar."
                }
            }
            for ($i = 0; $i -lt 3; $i++) {
                $confirmed = $tick -ge $beat[$i]
                $slot = $centerX + 2 * $offset[$i]
                $miss = $MissSecond -and $i -eq 1
                $cell = if (!$confirmed) { 0 } elseif ($miss) { 18 } else { 9 }
                for ($y = 0; $y -lt 9; $y++) {
                    for ($x = 0; $x -lt 9; $x++) {
                        $ink = $glyphs.GetPixel($cell + $x, $i * 9 + $y)
                        if ($ink.A -eq 0) { continue }
                        if ($bitmap.GetPixel($slot - 7 + 2 * $x, $top + 19 + 2 * $y).ToArgb() -ne $ink.ToArgb()) {
                            throw "Pictograma $($i + 1) diferente do atlas em $($frame.Name), no texel $x,$y."
                        }
                    }
                }
                $elapsed = $age - $beat[$i]
                $lit = !$miss -and $elapsed -ge 0 -and $elapsed -lt 2.5
                $pulseFrame = if ($elapsed -lt 0.5) { 0 } elseif ($elapsed -lt 1.25) { 1 } else { 2 }
                $sampleX = if ($pulseFrame -eq 0) { -5 } else { -6 }
                $base = $panel.GetPixel(48 + $offset[$i] + $sampleX, 10 + $phase * 32)
                $flash = $bitmap.GetPixel($slot + 2 * $sampleX + 1, $top + 21)
                $expectedGreen = [double]$base.G
                if ($lit) {
                    $glint = $pulse.GetPixel($pulseFrame * 15 + $sampleX + 7, 4)
                    $expectedGreen += ($glint.G - $base.G) * $glint.A / 255.0
                    $flashes++
                }
                if ([Math]::Abs($flash.G - $expectedGreen) -gt 3) {
                    throw "Alpha ou tempo incorreto no pulso do golpe $($i + 1) em $($frame.Name)."
                }
            }
        } finally { $bitmap.Dispose() }
        $matched++
    }
} finally { $glyphs.Dispose(); $panel.Dispose(); $progress.Dispose(); $pulse.Dispose() }
$expectedHud = if (Test-Path -LiteralPath (Join-Path $folder '044-p25.png')) { 200 } else { 170 }
if ($matched -ne $expectedHud -or $clear -ne 36) { throw "Cobertura incompleta: $matched quadros de HUD e $clear de saída." }
$expectedFlashes = if ($MissSecond) { 20 } else { 30 }
if ($flashes -ne $expectedFlashes) { throw "Faltam quadros dos pulsos: $flashes de $expectedFlashes." }
"HUD verificado do início ao fim do combo. Pictogramas, barra, moldura, alpha dos $flashes quadros de pulso e desaparecimento sincronizados."
