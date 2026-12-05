param(
    [Parameter(Mandatory)][string] $SpMovesets,
    [Parameter(Mandatory)][string] $Shine
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem
Add-Type -AssemblyName System.Drawing.Common
if (-not ('VfxAuditAlpha' -as [type])) {
    Add-Type -TypeDefinition @'
using System;
using System.Runtime.InteropServices;

public static class VfxAuditAlpha {
    public static int[] Read(IntPtr start, int stride, int width, int height) {
        var row = new byte[width * 4];
        var count = new int[3];
        for (int y = 0; y < height; y++) {
            Marshal.Copy(IntPtr.Add(start, y * stride), row, 0, row.Length);
            for (int x = 3; x < row.Length; x += 4) {
                int value = row[x];
                count[value == 0 ? 0 : value == 255 ? 2 : 1]++;
            }
        }
        return count;
    }
}
'@
}

$report = @(
    foreach ($path in @($SpMovesets, $Shine)) {
        $source = (Resolve-Path -LiteralPath $path).Path
        $archive = [IO.Compression.ZipFile]::OpenRead($source)
        try {
            $entries = @(
                foreach ($entry in $archive.Entries) {
                    if (-not $entry.Name.EndsWith('.png')) { continue }
                    $inputStream = $entry.Open()
                    $memory = [IO.MemoryStream]::new()
                    try {
                        $inputStream.CopyTo($memory)
                        $memory.Position = 0
                        $image = [Drawing.Bitmap]::new($memory)
                        try {
                            $area = [Drawing.Rectangle]::new(0, 0, $image.Width, $image.Height)
                            $data = $image.LockBits($area, [Drawing.Imaging.ImageLockMode]::ReadOnly,
                                [Drawing.Imaging.PixelFormat]::Format32bppArgb)
                            try {
                                $counts = [VfxAuditAlpha]::Read($data.Scan0, $data.Stride, $image.Width, $image.Height)
                            } finally { $image.UnlockBits($data) }
                            [ordered] @{
                                path = $entry.FullName
                                width = $image.Width
                                height = $image.Height
                                transparentPixels = $counts[0]
                                partialAlphaPixels = $counts[1]
                                opaquePixels = $counts[2]
                            }
                        } finally { $image.Dispose() }
                    } finally {
                        $inputStream.Dispose()
                        $memory.Dispose()
                    }
                }
            )
            [ordered] @{ jar = [IO.Path]::GetFileName($source); pngs = $entries }
        } finally { $archive.Dispose() }
    }
)

$resultDirectory = Join-Path $PSScriptRoot 'results'
New-Item -ItemType Directory -Path $resultDirectory -Force | Out-Null
ConvertTo-Json -InputObject $report -Depth 5 -Compress | Set-Content -LiteralPath (Join-Path $resultDirectory 'alpha.json') -Encoding utf8
$report | ForEach-Object { "$($_.jar) $($_.pngs.Count) PNGs decodificados" }
