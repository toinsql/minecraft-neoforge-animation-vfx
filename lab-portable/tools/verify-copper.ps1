param(
    [string] $RunDirectory = (Join-Path $PSScriptRoot '../run'),
    [string] $Captures = 'F:/Minecraft/Auditoria VFX/Combo de Cobre'
)

$ErrorActionPreference = 'Stop'
$passPattern = 'COPPER PASS role=([^ ]+) execution=([a-f0-9-]{36}) canceled=([a-f0-9-]{36}) distance=([^ ]+) impacts=2 captures=5 fabulous=true bloomMaskSamples=([1-9][0-9]*)'
$clientLogs = @{}
$runs = @{}
foreach ($role in 'actor', 'witness') {
    $log = Join-Path $RunDirectory "copper-$role/logs/latest.log"
    $clientLogs[$role] = $log
    $pass = @(Select-String -LiteralPath $log -Pattern $passPattern)
    if ($pass.Count -ne 1 -or (Select-String -LiteralPath $log -SimpleMatch 'COPPER FAIL')) {
        throw "Cliente $role não concluiu a captura validada."
    }
    $runs[$role] = $pass[0].Matches[0]
}

$execution = $runs.actor.Groups[2].Value
$canceled = $runs.actor.Groups[3].Value
if ($execution -ne $runs.witness.Groups[2].Value -or $canceled -ne $runs.witness.Groups[3].Value) {
    throw 'Os clientes observaram execuções diferentes.'
}

$serverLog = Join-Path $RunDirectory 'copper-server/logs/latest.log'
$phasePattern = 'phase=(\w+) tick=(\d+) hit=(\w+)'
foreach ($log in @($serverLog) + @($clientLogs.Values)) {
    $main = @(Select-String -LiteralPath $log -SimpleMatch "execution=$execution " |
        ForEach-Object { [regex]::Match($_.Line, $phasePattern) } | Where-Object Success)
    $stopped = @(Select-String -LiteralPath $log -SimpleMatch "execution=$canceled " |
        ForEach-Object { [regex]::Match($_.Line, $phasePattern) } | Where-Object Success)
    if ($main.Count -ne 3 -or (($main | ForEach-Object { $_.Groups[1].Value }) -join ',') -ne 'CHARGE,SWEEP,RETURN' -or
            $main[1].Groups[3].Value -ne 'true' -or $main[2].Groups[3].Value -ne 'true' -or
            [long]$main[1].Groups[2].Value - [long]$main[0].Groups[2].Value -ne 12 -or
            [long]$main[2].Groups[2].Value - [long]$main[0].Groups[2].Value -ne 26 -or
            $stopped.Count -ne 2 -or (($stopped | ForEach-Object { $_.Groups[1].Value }) -join ',') -ne 'CHARGE,CANCEL') {
        throw "Sequência ou confirmação incorreta em $log"
    }
}

foreach ($role in 'actor', 'witness') {
    $prefix = $runs[$role].Groups[1].Value
    foreach ($phase in '00-repouso', '01-carga', '02-corte', '03-retorno', '04-dissipacao') {
        $path = Join-Path $Captures "$prefix$phase.png"
        if ((Get-Item -LiteralPath $path).Length -lt 10000) { throw "PNG incompleto em $path" }
    }
    "$role · $($runs[$role].Groups[4].Value) blocos · 2 acertos · 5 PNGs · $($runs[$role].Groups[5].Value) amostras com bloom"
}
"Execução comum $execution · cancelamento comum $canceled"
