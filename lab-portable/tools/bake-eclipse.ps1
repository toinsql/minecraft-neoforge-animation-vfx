param([string] $Source = (Join-Path $PSScriptRoot '../art/eclipse-iris-source.png'))

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing.Common
$image = [Drawing.Bitmap]::new((Resolve-Path -LiteralPath $Source).Path)
$sprite = [Drawing.Bitmap]::new(128, 128, [Drawing.Imaging.PixelFormat]::Format32bppArgb)
try {
    if ($image.Width -ne $image.Height) { throw 'A textura de íris precisa ser quadrada.' }
    $graphics = [Drawing.Graphics]::FromImage($sprite)
    try {
        $graphics.CompositingMode = [Drawing.Drawing2D.CompositingMode]::SourceCopy
        $graphics.InterpolationMode = [Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
        $graphics.DrawImage($image, [Drawing.Rectangle]::new(0, 0, 128, 128))
    } finally { $graphics.Dispose() }
    $clear = $soft = $solid = 0
    for ($y = 0; $y -lt 128; $y++) {
        for ($x = 0; $x -lt 128; $x++) {
            $alpha = $sprite.GetPixel($x, $y).A
            if ($alpha -eq 0) { $clear++ }
            elseif ($alpha -lt 245) { $soft++ }
            else { $solid++ }
        }
    }
    if ($clear -lt 6144 -or $soft -lt 512 -or $solid -lt 512 -or $sprite.GetPixel(64, 64).A -ne 0) {
        throw 'A íris precisa de centro vazio, bordas com alpha e veios quase opacos.'
    }
    $asset = Join-Path $PSScriptRoot '../src/main/resources/assets/vfxlab/textures/fx/eclipse_iris.png'
    $sprite.Save($asset, [Drawing.Imaging.ImageFormat]::Png)
    "Íris RGBA 128×128: transparentes=$clear transição=$soft quase opacos=$solid"
} finally {
    $sprite.Dispose()
    $image.Dispose()
}
