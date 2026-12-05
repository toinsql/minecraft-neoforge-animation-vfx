param(
    [string] $InputFolder = (Join-Path ([Environment]::GetFolderPath('UserProfile')) 'Downloads'),
    [string] $OutputFolder = (Join-Path $PSScriptRoot 'results')
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem
$sources = [ordered]@{
    Punchy = 'punchy-3.2b-neoforge-1.21.1.jar'
    PunchyMoves = 'punchy-moves-1.0.9b-neoforge-1.21.1.jar'
    FluidFoolish = 'Fluid & Foolish 1.0.1 (1).zip'
    SPMovesets = 'spmovesets-1.20.1-2.0-SU.jar'
    Shine = 'shine-3.1.1+26.2.jar'
}
$rows = [Collections.Generic.List[object]]::new()
$summary = [Collections.Generic.List[object]]::new()
$culture = [Globalization.CultureInfo]::InvariantCulture

foreach ($source in $sources.GetEnumerator()) {
    $archive = [IO.Compression.ZipFile]::OpenRead((Join-Path $InputFolder $source.Value))
    try {
        $files = @($archive.Entries | Where-Object {
            $_.FullName -match '/(?:animations?|player_animation)/.+\.json$' -and $_.Length -gt 0
        })
        $before = $rows.Count
        foreach ($entry in $files) {
            $reader = [IO.StreamReader]::new($entry.Open())
            try {
                $document = $reader.ReadToEnd() | ConvertFrom-Json -AsHashtable -Depth 100
            } finally { $reader.Dispose() }
            if ($document.animations -isnot [Collections.IDictionary]) { continue }
            foreach ($clip in $document.animations.GetEnumerator()) {
                $bones = @()
                $tracks = 0
                $keyCount = 0
                $timeline = [Collections.Generic.SortedSet[double]]::new()
                if ($clip.Value.bones -is [Collections.IDictionary]) {
                    $bones = @($clip.Value.bones.Keys)
                    foreach ($bone in $clip.Value.bones.Values) {
                        foreach ($key in 'rotation', 'position', 'scale') {
                            if ($null -eq $bone[$key]) { continue }
                            $tracks++
                            if ($bone[$key] -isnot [Collections.IDictionary]) { continue }
                            foreach ($stamp in $bone[$key].Keys) {
                                $value = 0.0
                                if ([double]::TryParse($stamp, [Globalization.NumberStyles]::Float, $culture, [ref]$value)) {
                                    $keyCount++
                                    [void]$timeline.Add($value)
                                }
                            }
                        }
                    }
                }
                $rows.Add([pscustomobject]@{
                    source = $source.Key
                    file = $entry.FullName
                    clip = $clip.Key
                    seconds = $clip.Value.animation_length
                    loop = $clip.Value.loop
                    bones = ($bones -join ',')
                    tracks = $tracks
                    keyframes = $keyCount
                    eventTracks = (@('timeline', 'sound_effects', 'particle_effects') |
                        Where-Object { $null -ne $clip.Value[$_] }) -join ','
                    distinctTimes = $timeline.Count
                })
            }
        }
        $summary.Add([pscustomobject]@{
            source = $source.Key
            animationJson = $files.Count
            clips = $rows.Count - $before
            animationClasses = @($archive.Entries | Where-Object FullName -Match '/animation/.+\.class$').Count
        })
    } finally { $archive.Dispose() }
}
$rows | Export-Csv -NoTypeInformation -Encoding utf8 -Path (Join-Path $OutputFolder 'motion-clips.csv')
$summary | ConvertTo-Json | Set-Content -Encoding utf8 (Join-Path $OutputFolder 'motion-summary.json')
$summary
