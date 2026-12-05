param(
    [string] $RunDirectory = (Join-Path $PSScriptRoot '../run'),
    [string] $Actor = 'QuartzObserver',
    [string] $Witness = 'witness',
    [string] $ServerRun = 'server',
    [switch] $Eclipse
)

$ErrorActionPreference = 'Stop'
$serverLog = Join-Path $RunDirectory "$ServerRun/logs/latest.log"
$observerLog = Join-Path $RunDirectory 'observer/logs/latest.log'
$clientLog = Join-Path $RunDirectory "$Witness/logs/latest.log"
$escapedActor = [regex]::Escape($Actor)
$kinds = if ($Eclipse) { @('pulse', 'field', 'eclipse') } else { @('pulse', 'field') }
$startPattern = "VFX start ($($kinds -join '|')) actor=$escapedActor execution=([0-9a-f-]{36})"
$starts = (Select-String -LiteralPath $serverLog -Pattern $startPattern).Matches | Select-Object -Last $kinds.Count
if (@($starts).Count -ne $kinds.Count -or @($starts | ForEach-Object { $_.Groups[1].Value } | Sort-Object -Unique).Count -ne $kinds.Count) {
    throw "O log do servidor precisa registrar cada habilidade esperada ($($kinds -join ', '))."
}

foreach ($cast in $starts) {
    $kind = $cast.Groups[1].Value
    $id = $cast.Groups[2].Value
    $pattern = "VFX impact $kind execution=$id"
    $mainCount = @(Select-String -LiteralPath $clientLog -SimpleMatch $pattern).Count
    $observerCount = @(Select-String -LiteralPath $observerLog -SimpleMatch $pattern).Count
    if ($mainCount -ne 1 -or $observerCount -ne 1) {
        throw "$kind $id chegou $mainCount vez(es) ao cliente principal e $observerCount ao observador."
    }
    "$kind $id · exatamente um impacto em cada cliente"
}
