param([Parameter(Mandatory)][string] $Captures)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing.Common
$folder = Join-Path $Captures 'distante'
$reference = [Drawing.Bitmap]::new((Join-Path $folder '057.png'))
$coverage = @{}

try {
    # Sky on both sides of the beam in the fixed daylight arena.
    for ($tick = 58; $tick -le 112; $tick++) {
        $frame = [Drawing.Bitmap]::new((Join-Path $folder ('{0:000}.png' -f $tick)))
        try {
            $changed = 0
            for ($y = 155; $y -lt 245; $y += 2) {
                for ($x = 332; $x -lt 532; $x += 2) {
                    if ($x -gt 415 -and $x -lt 450) { continue }
                    $a = $reference.GetPixel($x, $y)
                    $b = $frame.GetPixel($x, $y)
                    $difference = [Math]::Abs([int]$a.R - [int]$b.R) +
                        [Math]::Abs([int]$a.G - [int]$b.G) + [Math]::Abs([int]$a.B - [int]$b.B)
                    if ($difference -ge 40) { $changed++ }
                }
            }
            $coverage[$tick] = $changed
        } finally { $frame.Dispose() }
    }
} finally { $reference.Dispose() }

$body = 72..92 | ForEach-Object { $coverage[$_] } | Measure-Object -Minimum -Maximum
if ($body.Minimum -lt 900) { throw "A casca distante perdeu área ou contraste na sustentação: mínimo $($body.Minimum)." }
if ($coverage[62] -gt 40 -or $coverage[68] -ge $body.Minimum -or $coverage[99] -ge $body.Minimum) {
    throw 'A casca precisa ter abertura e dissipação distintas da sustentação.'
}
foreach ($tick in 106..112) {
    if ($coverage[$tick] -gt 30) { throw "A casca distante ainda aparece no tick $tick." }
}
"Casca verificada em 55 quadros distantes. Sustentação com $($body.Minimum) a $($body.Maximum) amostras visíveis e retorno limpo a partir do tick 106."
