param([Parameter(Mandatory)][string] $Captures, [switch] $LeftHand)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing.Common
$folder = Join-Path $Captures 'primeira-pessoa'

# Fixed daytime arena, yellow sleeves and cyan edge on the Stormheart.
$maxSleeve = 0
foreach ($tick in 58..63) {
    foreach ($partial in '', '-p25', '-p50', '-p75') {
        $name = '{0:000}{1}.png' -f $tick, $partial
        $frame = [Drawing.Bitmap]::new((Join-Path $folder $name))
        try {
            $sleeve = 0
            for ($y = 200; $y -lt 420; $y += 3) {
                for ($x = 20; $x -lt 834; $x += 3) {
                    if ($x -gt 357 -and $x -lt 500) { continue }
                    $p = $frame.GetPixel($x, $y)
                    if ($p.R -ge 130 -and $p.G -ge 60 -and $p.B -le 85 -and
                        ($p.R - $p.G) -gt 36 -and ($p.G - $p.B) -gt 26) { $sleeve++ }
                }
            }
            if ($sleeve -gt 400) { throw "As mangas cobrem demais o enquadramento em $name, com $sleeve amostras." }
            $maxSleeve = [Math]::Max($maxSleeve, $sleeve)
        } finally { $frame.Dispose() }
    }
}

$minBlade = [int]::MaxValue
foreach ($name in '058-p25', '059', '060', '061', '063') {
    $frame = [Drawing.Bitmap]::new((Join-Path $folder "$name.png"))
    try {
        $blade = 0
        for ($y = 185; $y -lt 420; $y += 2) {
            for ($x = 448; $x -lt 720; $x += 2) {
                $sampleX = if ($LeftHand) { $frame.Width - 1 - $x } else { $x }
                $p = $frame.GetPixel($sampleX, $y)
                if ($p.R -le 154 -and $p.G -ge 205 -and $p.B -ge 190 -and
                    ($p.G - $p.R) -ge 55 -and ($p.B - $p.G) -le 26) { $blade++ }
            }
        }
        if ($blade -lt 50) { throw "A borda da lâmina perdeu leitura em $name, com $blade amostras." }
        $minBlade = [Math]::Min($minBlade, $blade)
    } finally { $frame.Dispose() }
}

"Soltura verificada em 24 quadros. Máximo de $maxSleeve amostras nas mangas e mínimo de $minBlade na borda da espada nos cinco quadros de conferência."
