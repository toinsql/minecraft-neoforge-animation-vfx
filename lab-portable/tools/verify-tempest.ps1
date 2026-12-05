param(
    [string] $RunDirectory = (Join-Path $PSScriptRoot '../run'),
    [string] $Captures = 'F:/Minecraft/Auditoria VFX/Coracao da Tempestade'
)

$ErrorActionPreference = 'Stop'
$actor = Join-Path $RunDirectory 'tempest-actor/logs/latest.log'
$witness = Join-Path $RunDirectory 'tempest-witness/logs/latest.log'
$server = Join-Path $RunDirectory 'tempest-server/logs/latest.log'
$id = ''
foreach ($log in $actor, $witness) {
    $match = @(Select-String -LiteralPath $log -Pattern 'TEMPEST PASS role=\w+ execution=([a-f0-9-]{36}) distance=36\.89\S* hits=3 finale=1 shots=9 mask=[1-9][0-9]*')
    if ($match.Count -ne 1 -or (Select-String -LiteralPath $log -SimpleMatch 'TEMPEST FAIL')) {
        throw "Captura incompleta em $log"
    }
    $seen = $match[0].Matches[0].Groups[1].Value
    if ($id -and $id -ne $seen) { throw 'Os dois clientes registraram execuções diferentes.' }
    $id = $seen
}

$pattern = "actor=TempestActor execution=$id phase=(\w+) tick=(\d+) hit=(\w+)"
$beats = @((Select-String -LiteralPath $server -Pattern $pattern) | ForEach-Object { $_.Matches[0] })
$expected = 'TEMPEST', 'SWEEP', 'RETURN', 'CRUSH', 'FOCUS', 'FINALE'
$ages = 0, 12, 26, 40, 44, 58
if ($beats.Count -ne $expected.Length) { throw 'Número de fases errado no servidor.' }
$start = [long]$beats[0].Groups[2].Value
for ($i = 0; $i -lt $beats.Count; $i++) {
    $beat = $beats[$i]
    $hit = $i -in 1, 2, 3, 5
    if ($beat.Groups[1].Value -ne $expected[$i] -or [long]$beat.Groups[2].Value - $start -ne $ages[$i] -or
            $beat.Groups[3].Value -ne $hit.ToString()) {
        throw "Fase inválida no servidor: $($beat.Value)"
    }
}

foreach ($view in 'primeira-pessoa', 'distante') {
    foreach ($shot in '00-repouso', '01-carga', '02-corte', '03-reversao', '04-descida',
            '05-compressao', '06-erupcao', '07-dominio', '08-dissipacao') {
        $png = Join-Path $Captures "$view-$shot.png"
        $bytes = [IO.File]::ReadAllBytes($png)
        if ($bytes.Length -lt 15000 -or [BitConverter]::ToString($bytes, 0, 8) -ne '89-50-4E-47-0D-0A-1A-0A' -or
                [BitConverter]::ToString($bytes, 16, 8) -ne '00-00-04-4C-00-00-02-94') {
            throw "PNG inválido ou fora de 1100 × 660: $png"
        }
    }
}

$measures = @((Select-String -LiteralPath $actor -Pattern 'TEMPEST p95 mode=(\w+) ms=(\d+\.\d+) frames=180') |
    ForEach-Object { $_.Matches[0].Value })
if ($measures.Count -ne 3) { throw 'Faltou uma medição de p95.' }
'Coração da Tempestade · NeoForge 1.21.1 · Fabulous · 1100 × 660'
"Execução comum: $id"
'Distância entre câmeras: 36,89 blocos'
'Acertos nos ticks 12, 26 e 40 · Compressão no 44 · Finalizador no 58'
'18 capturas verificadas · p95 local com câmera e domínio fixos'
$measures
