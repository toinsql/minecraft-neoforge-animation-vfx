param(
    [Parameter(Mandatory)][ValidateSet('spmovesets', 'shine')][string] $Mod,
    [string] $RuntimeCache = (Join-Path $env:APPDATA 'PrismLauncher'),
    [string] $Downloads = (Join-Path $env:USERPROFILE 'Downloads'),
    [string] $CaptureRoot = 'F:/Minecraft/Auditoria VFX',
    [switch] $PrepareOnly,
    [switch] $SpmVisualOnly,
    [switch] $SpmNativeOnly,
    [switch] $SpmDistant
)

$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false
$fabric = $Mod -eq 'shine'
if ($SpmDistant) { $SpmVisualOnly = $true }
if ($fabric -and ($SpmVisualOnly -or $SpmNativeOnly)) { throw 'Os modos separados são específicos do SPMovesets.' }
if ($SpmVisualOnly -and $SpmNativeOnly) { throw 'Selecione uma das fases do SPMovesets.' }
$folder = if ($fabric) { 'shine-fabric-26.2' } else { 'spmovesets-forge-1.20.1' }
$version = if ($fabric) { '26.2' } else { '1.20.1' }
$loader = if ($fabric) { 'net.fabricmc.fabric-loader/0.19.3' } else { 'net.minecraftforge/47.4.28' }
$suite = Join-Path $PSScriptRoot $folder
$runFolder = if ($SpmDistant) { 'run/client-distant' }
    elseif ($SpmVisualOnly) { 'run/client-visual' }
    else { 'run/client' }
$run = (New-Item -ItemType Directory -Force -Path (Join-Path $suite $runFolder)).FullName
$mods = (New-Item -ItemType Directory -Force -Path (Join-Path $run 'mods')).FullName
$binaryCache = (New-Item -ItemType Directory -Force -Path (Join-Path $suite 'run/downloads')).FullName
$root = Split-Path $PSScriptRoot
$base = Get-Content -LiteralPath (Join-Path $RuntimeCache "meta/net.minecraft/$version.json") -Raw | ConvertFrom-Json
$lwjgl = Get-Content -LiteralPath (Join-Path $RuntimeCache "meta/org.lwjgl3/$($base.requires.suggests).json") -Raw | ConvertFrom-Json
$loaderMeta = Get-Content -LiteralPath (Join-Path $RuntimeCache "meta/$loader.json") -Raw | ConvertFrom-Json
$javaHome = if ($fabric) { 'java/java-runtime-epsilon' } else { 'java/java-runtime-gamma' }
$java = Join-Path $RuntimeCache "$javaHome/bin/java.exe"
$javac = Join-Path $RuntimeCache "$javaHome/bin/javac.exe"
$toolJar = Join-Path $RuntimeCache "$javaHome/bin/jar.exe"

function Get-MavenRelativePath([string] $Coordinate) {
    $parts = $Coordinate.Split(':')
    $group, $artifact, $release = $parts[0..2]
    $classifier = if ($parts.Count -gt 3) { "-$($parts[3])" } else { '' }
    "$($group.Replace('.', '/'))/$artifact/$release/$artifact-$release$classifier.jar"
}

function Test-LibraryApplies($Library) {
    if (!$Library.rules) { return $true }
    $allow = $false
    foreach ($rule in $Library.rules) {
        if ($rule.os.name -and $rule.os.name -ne 'windows') { continue }
        if ($rule.os.arch -and $rule.os.arch -notin @('amd64', 'x86_64')) { continue }
        $allow = $rule.action -eq 'allow'
    }
    return $allow
}

function Get-Artifact($Library) {
    $rel = Get-MavenRelativePath $Library.name
    $file = Join-Path $RuntimeCache "libraries/$rel"
    if (Test-Path -LiteralPath $file) { return (Resolve-Path -LiteralPath $file).Path }
    $file = Join-Path $binaryCache (Split-Path $rel -Leaf)
    if (Test-Path -LiteralPath $file) { return $file }
    $uri = if ($Library.downloads.artifact.url) { $Library.downloads.artifact.url }
        elseif ($Library.url) { "$($Library.url.TrimEnd('/'))/$rel" }
        else { throw "Biblioteca não encontrada no cache. $rel" }
    $hash = $Library.downloads.artifact.sha1
    if (!$hash) {
        $body = (Invoke-WebRequest -Uri "$uri.sha1" -TimeoutSec 25).Content
        $hash = if ($body -is [byte[]]) { [Text.Encoding]::UTF8.GetString($body).Trim() } else { $body.Trim() }
    }
    Get-VerifiedDownload $uri $file $hash
}

function Get-VerifiedDownload([string] $Uri, [string] $Destination, [string] $Sha1) {
    if (!(Test-Path -LiteralPath $Destination)) {
        $pending = "$Destination.part"
        Invoke-WebRequest -Uri $Uri -OutFile $pending -TimeoutSec 30
        if ((Get-FileHash -LiteralPath $pending -Algorithm SHA1).Hash -ne $Sha1) {
            throw "Hash diferente do publicado para $Uri"
        }
        Move-Item -LiteralPath $pending -Destination $Destination
    }
    (Resolve-Path -LiteralPath $Destination).Path
}

$libraries = @($base.libraries) + @($lwjgl.libraries) + @($loaderMeta.libraries)
$chosen = [ordered]@{}
foreach ($lib in $libraries) {
    if (!$lib.name -or !(Test-LibraryApplies $lib)) { continue }
    $parts = $lib.name.Split(':')
    $key = ($parts[0..1] -join ':') + ':' + $parts[3]
    $chosen[$key] = $lib
}
$cp = @($chosen.Values | ForEach-Object { Get-Artifact $_ })
$clientJar = Get-Artifact $base.mainJar
$main = $loaderMeta.mainClass
$jvm = @('-Xms512m', '-Xmx2200m', '-Dfile.encoding=UTF-8')
$captureFolder = if ($fabric) { 'Shine/Fabric-26.2' }
    elseif ($SpmDistant) { 'SPMovesets/distante' }
    else { 'SPMovesets/primeira-pessoa' }
$captureDir = Join-Path $CaptureRoot $captureFolder
if (!$PrepareOnly -and !$SpmNativeOnly) {
    $jvm += "-Daudit.captureDir=$((New-Item -ItemType Directory -Force -Path $captureDir).FullName)"
}
$testClasspath = $cp + $clientJar
if ($fabric) {
    $original = 'shine-3.1.1+26.2.jar'
    $dependencies = 'fabric-api-0.152.1+26.2.jar', 'sodium-fabric-0.9.2+mc26.2.jar'
    $testModules = @(
        @{ name = 'fabric-client-gametest-api-v1'; version = '5.1.0+db5795489c' },
        @{ name = 'fabric-gametest-api-v1'; version = '4.0.21+4a7fa0819c' }
    )
    foreach ($testModule in $testModules) {
        $entry = $testModule.name
        $release = $testModule.version
        $artifact = Get-Artifact @{
            name = "net.fabricmc.fabric-api:${entry}:${release}"
            url = 'https://maven.fabricmc.net'
        }
        Copy-Item -LiteralPath $artifact -Destination $mods -Force
        $testClasspath += $artifact
    }
    $jvm += @('-Dfabric.client.gametest', '-Dfabric.client.gametest.disableNetworkSynchronizer=true')
} else {
    $original = 'spmovesets-1.20.1-2.0-SU.jar'
    $dependencies = 'geckolib-forge-1.20.1-4.8.6.jar', 'player-animation-lib-forge-1.0.2-rc1+1.20.jar'
    $cachedLibs = Join-Path $RuntimeCache 'libraries'
    $forgePrefix = 'net/minecraftforge/forge/1.20.1-47.4.28/forge-1.20.1-47.4.28'
    $testClasspath = @(
        (Join-Path $cachedLibs "$forgePrefix-client.jar"),
        (Join-Path $cachedLibs "$forgePrefix-universal.jar"),
        (Join-Path $cachedLibs 'net/minecraft/client/1.20.1-20230612.114412/client-1.20.1-20230612.114412-srg.jar'),
        (Join-Path $cachedLibs 'net/minecraftforge/javafmllanguage/1.20.1-47.4.28/javafmllanguage-1.20.1-47.4.28.jar'),
        (Join-Path $cachedLibs 'net/minecraftforge/fmlcore/1.20.1-47.4.28/fmlcore-1.20.1-47.4.28.jar')
    ) + $cp
    if ($testClasspath | Where-Object { !(Test-Path -LiteralPath $_) }) {
        throw 'O cliente Forge 47.4.28 precisa estar instalado no cache de runtime informado.'
    }
    $jvm += "-Dforgewrapper.librariesDir=$cachedLibs"
    if ($SpmVisualOnly) { $jvm += '-Dspm.audit.visualOnly=true' }
    if ($SpmNativeOnly) { $jvm += '-Dspm.audit.nativeOnly=true' }
    if ($SpmDistant) { $jvm += '-Dspm.audit.distant=true' }
}

$sourceJar = Join-Path $Downloads $original
$audit = Get-Content -LiteralPath (Join-Path $root "audit/results/$Mod.json") -Raw | ConvertFrom-Json
if ((Get-FileHash -LiteralPath $sourceJar -Algorithm SHA256).Hash -ne $audit.sha256) {
    throw "O JAR $original não corresponde ao artefato inventariado."
}
Copy-Item -LiteralPath $sourceJar -Destination $mods -Force
foreach ($dep in $dependencies) {
    Copy-Item -LiteralPath (Join-Path $root ".cache/original-deps/$dep") -Destination $mods -Force
}
$testClasspath += Join-Path $mods $original
$source = Join-Path $suite 'src/main'
$classes = (New-Item -ItemType Directory -Force -Path (Join-Path $suite 'run/classes')).FullName
$sources = @(Get-ChildItem -LiteralPath (Join-Path $source 'java') -Recurse -Filter '*.java' | ForEach-Object FullName)
& $javac '-proc:none' '-encoding' 'UTF-8' '-cp' ($testClasspath -join ';') '-d' $classes @sources
if ($LASTEXITCODE -ne 0) { throw "Compilação da sonda falhou ($LASTEXITCODE)." }
& $toolJar '--create' '--file' (Join-Path $mods 'original-audit-probe.jar') '-C' $classes '.' '-C' (Join-Path $source 'resources') '.'
if ($LASTEXITCODE -ne 0) { throw "Empacotamento da sonda falhou ($LASTEXITCODE)." }

$assets = Join-Path $RuntimeCache 'assets'
$arguments = @('--username', 'QuartzAudit', '--version', $version, '--gameDir', $run,
    '--assetsDir', $assets, '--assetIndex', $base.assetIndex.id, '--uuid', '6a323eb0-40e8-3e67-8f62-e719cd870909',
    '--accessToken', '0', '--versionType', 'release', '--width', '854', '--height', '480')
if (!$fabric) {
    $arguments += @('--userType', 'legacy', '--launchTarget', 'forgeclient', '--fml.forgeVersion', '47.4.28',
        '--fml.mcVersion', '1.20.1', '--fml.forgeGroup', 'net.minecraftforge', '--fml.mcpVersion', '20230612.114412')
}
$all = $jvm + @('-cp', (($cp + $clientJar) -join ';'), $main) + $arguments
$argFile = Join-Path $run 'java.args'
$all | ForEach-Object { '"' + $_.Replace('\', '/').Replace('"', '\"') + '"' } | Set-Content -LiteralPath $argFile -Encoding utf8NoBOM
if ($PrepareOnly) { Write-Output "Preparado $folder"; return }
Push-Location -LiteralPath $run
try {
    & $java "@$argFile" 2>&1 | Tee-Object -FilePath 'console.txt'
    if ($LASTEXITCODE -ne 0) { throw "O cliente $folder encerrou com código $LASTEXITCODE." }
} finally { Pop-Location }
