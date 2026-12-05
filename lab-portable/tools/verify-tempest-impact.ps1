param(
    [Parameter(Mandatory)][string] $Captures,
    [Parameter(Mandatory)][ValidateRange(1, 65535)][int] $Port,
    [switch] $MissSecond
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing.Common

function Measure-EdgeTint($Folder, $Name) {
    $frame = [Drawing.Bitmap]::new((Join-Path $Folder "$Name.png"))
    try {
        $sum = 0
        for ($y = 8; $y -lt 18; $y++) {
            for ($x = 8; $x -lt 18; $x++) {
                $pixel = $frame.GetPixel($x, $y)
                $sum += [int]$pixel.R - [int]$pixel.G
            }
        }
        return $sum / 100
    } finally { $frame.Dispose() }
}

# Esta amostra fica no céu da arena de revisão diurna, fora da geometria do finalizador.
$near = Join-Path $Captures 'primeira-pessoa'
$far = Join-Path $Captures 'distante'
$pre = Measure-EdgeTint $near '057-p75'
$rise = (Measure-EdgeTint $near '058-p25') - $pre
$recovery = [Math]::Abs((Measure-EdgeTint $near '061') - $pre)
$farPre = Measure-EdgeTint $far '057-p75'
$farRise = [Math]::Abs((Measure-EdgeTint $far '058-p25') - $farPre)
if ($rise -lt 8 -or $recovery -gt 3 -or $farRise -gt 3) {
    throw "Clarão periférico fora da janela ou da distância: pico=$rise, recuperação=$recovery, distante=$farRise."
}

$execution = $null
$phases = if ($MissSecond) { 'SWEEP,CRUSH,FINALE' } else { 'SWEEP,RETURN,CRUSH,FINALE' }
$actorLog = Join-Path $PSScriptRoot "../run/tempest-review-$Port-actor/logs/latest.log"
$single = (Get-Content -LiteralPath $actorLog -Raw) -match 'TEMPEST single-client execution=[a-f0-9-]{36} views=3'
$roles = if ($single) { 'actor' } else { 'actor', 'pose', 'witness' }
foreach ($role in $roles) {
    $log = Join-Path $PSScriptRoot "../run/tempest-review-$Port-$role/logs/latest.log"
    $entries = Get-Content -LiteralPath $log -Raw
    $replay = [regex]::Match($entries, 'TEMPEST REPLAY PASS role=\w+ execution=([a-f0-9-]{36})')
    if (!$replay.Success -or ($execution -and $execution -ne $replay.Groups[1].Value)) {
        throw "Replay ausente ou execução divergente em $role."
    }
    $execution = $replay.Groups[1].Value
    $sounds = [regex]::Matches($entries, "TEMPEST sound execution=$execution phase=(\w+)")
    if (($sounds.Groups | Where-Object Name -eq '1' | ForEach-Object Value) -join ',' -cne $phases) {
        throw "Sons ausentes, duplicados ou fora de ordem em $role."
    }
}
"Clarão verificado: aumento de {0:N2} na amostra em primeira pessoa, recuperação de {1:N2}, e variação distante de {2:N2}." -f $rise, $recovery, $farRise
"Batidas com som acionadas uma vez em cada cliente: $phases."
