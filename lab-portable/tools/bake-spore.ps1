param([Parameter(Mandatory)][string] $Source)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing.Common
$assetRoot = Join-Path $PSScriptRoot '../src/main/resources/assets/vfxlab/textures/particle'
New-Item -ItemType Directory -Force -Path $assetRoot | Out-Null
$sourcePath = (Resolve-Path -LiteralPath $Source).Path
$image = [Drawing.Bitmap]::new($sourcePath)
try {
    $minX = $image.Width
    $minY = $image.Height
    $maxX = -1
    $maxY = -1
    for ($y = 0; $y -lt $image.Height; $y++) {
        for ($x = 0; $x -lt $image.Width; $x++) {
            if ($image.GetPixel($x, $y).A -lt 12) { continue }
            $minX = [math]::Min($minX, $x)
            $minY = [math]::Min($minY, $y)
            $maxX = [math]::Max($maxX, $x)
            $maxY = [math]::Max($maxY, $y)
        }
    }
    if ($maxX -lt 0) { throw 'A fonte não possui pixels visíveis.' }
    $width = [math]::Max($maxX - $minX + 1, $maxY - $minY + 1)
    $size = [int] [math]::Ceiling($width * 1.20)
    $left = [int] (($minX + $maxX - $size + 1) / 2)
    $top = [int] (($minY + $maxY - $size + 1) / 2)
    $sprite = [Drawing.Bitmap]::new(32, 32, [Drawing.Imaging.PixelFormat]::Format32bppArgb)
    try {
        $graphics = [Drawing.Graphics]::FromImage($sprite)
        try {
            $graphics.Clear([Drawing.Color]::Transparent)
            $graphics.CompositingMode = [Drawing.Drawing2D.CompositingMode]::SourceCopy
            $graphics.InterpolationMode = [Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
            $graphics.DrawImage($image, [Drawing.Rectangle]::new(0, 0, 32, 32),
                [Drawing.Rectangle]::new($left, $top, $size, $size), [Drawing.GraphicsUnit]::Pixel)
        } finally { $graphics.Dispose() }
        $sprite.Save((Join-Path $assetRoot 'moss_spore.png'), [Drawing.Imaging.ImageFormat]::Png)
    } finally { $sprite.Dispose() }
} finally { $image.Dispose() }
