param(
    [Parameter(Mandatory)][string] $Captures,
    [string] $Previous = 'F:/Minecraft/Auditoria VFX/Tempestade curvas ordenadas'
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing.Common

function Count-Cyan([string] $Root, [string] $Tick) {
    $path = Join-Path $Root "pose/$Tick.png"
    $bitmap = [Drawing.Bitmap]::new($path)
    try {
        $pixels = 0
        # This part of the arena contains sky and the old ascending ribbon.
        for ($y = 8; $y -lt 132; $y += 2) {
            for ($x = 10; $x -lt 350; $x += 2) {
                $c = $bitmap.GetPixel($x, $y)
                if ($c.G -ge 40 -and $c.G - $c.R -ge 12 -and $c.B - $c.R -ge 6) { $pixels++ }
            }
        }
        return $pixels
    } finally { $bitmap.Dispose() }
}

$before = Count-Cyan $Previous '038'
if ($before -lt 100) { throw "A rodada de referência não mostrou a interferência: $before amostras." }
$active = 28..33 | ForEach-Object { Count-Cyan $Captures ('{0:000}' -f $_) } | Measure-Object -Maximum
if ($active.Maximum -lt 100) { throw "A reversão ficou invisível: $($active.Maximum) amostras durante o golpe." }
foreach ($tick in '036','037','038','038-p25','038-p50','038-p75','039','039-p25','039-p50','039-p75') {
    $after = Count-Cyan $Captures $tick
    if ($after -gt 8) { throw "A reversão invadiu a preparação da descida no quadro $tick ($after amostras)." }
}
"Reversão visível no pico, com $($active.Maximum) amostras. Preparação sem a faixa ciano em dez quadros. No tick 38 anterior havia $before amostras."
