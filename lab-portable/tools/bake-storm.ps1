$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing.Common
$root = Join-Path $PSScriptRoot '../src/main/resources/assets/vfxlab/textures'
$sourcePath = (Resolve-Path (Join-Path $PSScriptRoot '../art/storm-streak-source.png')).Path
$source = [Drawing.Bitmap]::new($sourcePath)
$sprite = [Drawing.Bitmap]::new(96, 24, [Drawing.Imaging.PixelFormat]::Format32bppArgb)
try {
    $graphics = [Drawing.Graphics]::FromImage($sprite)
    try {
        $graphics.CompositingMode = [Drawing.Drawing2D.CompositingMode]::SourceCopy
        $graphics.InterpolationMode = [Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
        $crop = [Drawing.Rectangle]::new(0, [int]($source.Height * 0.20), $source.Width, [int]($source.Height * 0.60))
        $graphics.DrawImage($source, [Drawing.Rectangle]::new(0, 0, 96, 24), $crop, [Drawing.GraphicsUnit]::Pixel)
    } finally { $graphics.Dispose() }
    $clear = 0
    for ($y = 0; $y -lt 24; $y++) {
        for ($x = 0; $x -lt 96; $x++) {
            $pixel = $sprite.GetPixel($x, $y)
            if ($pixel.A -lt 105 -or $y -lt 3 -or $y -gt 20) {
                $sprite.SetPixel($x, $y, [Drawing.Color]::Transparent)
                $clear++
            } elseif ($pixel.G -gt $pixel.R + 15) {
                $sprite.SetPixel($x, $y, [Drawing.Color]::FromArgb(233, 125, 219, 234))
            } elseif ($pixel.R -gt 220 -and $pixel.G -gt 214) {
                $sprite.SetPixel($x, $y, [Drawing.Color]::FromArgb(255, 240, 246, 255))
            } elseif ($pixel.R -gt 177) {
                $sprite.SetPixel($x, $y, [Drawing.Color]::FromArgb(219, 190, 163, 235))
            } else {
                $sprite.SetPixel($x, $y, [Drawing.Color]::FromArgb(160, 124, 88, 189))
            }
        }
    }
    if ($clear -lt 1500 -or $clear -gt 2240) { throw "Transparência da fita fora do orçamento: $clear texels" }
    $sprite.Save((Join-Path $root 'fx/storm_streak.png'), [Drawing.Imaging.ImageFormat]::Png)
    "Fita vanilla · 96×24 · $clear texels transparentes"
} finally {
    $source.Dispose()
    $sprite.Dispose()
}
