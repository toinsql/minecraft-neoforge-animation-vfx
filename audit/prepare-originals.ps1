param(
    [Parameter(Mandatory)][string] $SpMovesets,
    [Parameter(Mandatory)][string] $Shine,
    [Parameter(Mandatory)][string] $DependencyDirectory,
    [string] $PrismData = (Join-Path $env:APPDATA 'PrismLauncher')
)

$ErrorActionPreference = 'Stop'
$instanceRoot = (Resolve-Path -LiteralPath (Join-Path $PrismData 'instances')).Path
$dependencyRoot = (Resolve-Path -LiteralPath $DependencyDirectory).Path
$profiles = @(
    @{
        Key = 'codex-vfx-reference-spmovesets'
        Name = 'Codex VFX Audit - SPMovesets'
        Source = $SpMovesets
        Minecraft = '1.20.1'
        Loader = 'net.minecraftforge'
        LoaderVersion = '47.4.28'
        Java = 'java-runtime-gamma'
        Libraries = @('geckolib-forge-1.20.1-4.8.6.jar', 'player-animation-lib-forge-1.0.2-rc1+1.20.jar')
    },
    @{
        Key = 'codex-vfx-reference-shine'
        Name = 'Codex VFX Audit - Shine'
        Source = $Shine
        Minecraft = '26.2'
        Loader = 'net.fabricmc.fabric-loader'
        LoaderVersion = '0.19.3'
        Java = 'java-runtime-epsilon'
        Libraries = @('fabric-api-0.152.1+26.2.jar', 'sodium-fabric-0.9.2+mc26.2.jar')
    }
)

foreach ($profile in $profiles) {
    $instance = Join-Path $instanceRoot $profile.Key
    if (Test-Path -LiteralPath $instance) {
        throw "O perfil de auditoria já existe e foi preservado. $instance"
    }
    $java = (Resolve-Path -LiteralPath (Join-Path $PrismData "java/$($profile.Java)/bin/javaw.exe")).Path
    $mods = @((Resolve-Path -LiteralPath $profile.Source).Path)
    foreach ($library in $profile.Libraries) {
        $mods += (Resolve-Path -LiteralPath (Join-Path $dependencyRoot $library)).Path
    }
    $profile.Instance = $instance
    $profile.JavaPath = $java.Replace('\', '/')
    $profile.Mods = $mods
}

foreach ($profile in $profiles) {
    $modsPath = Join-Path $profile.Instance 'minecraft/mods'
    New-Item -ItemType Directory -Path $modsPath -Force | Out-Null
    foreach ($mod in $profile.Mods) {
        Copy-Item -LiteralPath $mod -Destination $modsPath
    }
    @{
        formatVersion = 1
        components = @(
            @{ uid = 'net.minecraft'; version = $profile.Minecraft; important = $true },
            @{ uid = $profile.Loader; version = $profile.LoaderVersion }
        )
    } | ConvertTo-Json -Depth 4 | Set-Content -LiteralPath (Join-Path $profile.Instance 'mmc-pack.json') -Encoding utf8
    @(
        'InstanceType=OneSix'
        "name=$($profile.Name)"
        'iconKey=default'
        'OverrideJavaLocation=true'
        "JavaPath=$($profile.JavaPath)"
        'OverrideMemory=true'
        'MinMemAlloc=512'
        'MaxMemAlloc=4096'
    ) | Set-Content -LiteralPath (Join-Path $profile.Instance 'instance.cfg') -Encoding utf8
    Write-Output "$($profile.Key) $($profile.Instance)"
}
