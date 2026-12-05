param([Parameter(ValueFromRemainingArguments)][string[]] $GradleArguments)

$ErrorActionPreference = 'Stop'
$labEntry = Get-Item -LiteralPath (Join-Path $PSScriptRoot '..')
$lab = if ($labEntry.LinkType -eq 'Junction') { $labEntry.Target } else { $labEntry.FullName }
$project = Split-Path -Parent $lab
$gradleCache = Join-Path $project 'gradle-cache'
$javaScratch = Join-Path $project 'java-tmp'
$localJava = 'C:/Program Files/Eclipse Adoptium/jdk-21.0.12.101-hotspot'
[void][IO.Directory]::CreateDirectory($gradleCache)
[void][IO.Directory]::CreateDirectory($javaScratch)

$previousCache = $env:GRADLE_USER_HOME
$previousJava = $env:JAVA_HOME
$previousJavaOptions = $env:JAVA_TOOL_OPTIONS
Push-Location -LiteralPath $lab
try {
    $env:GRADLE_USER_HOME = $gradleCache
    if (!$env:JAVA_HOME -and (Test-Path -LiteralPath (Join-Path $localJava 'bin/java.exe'))) {
        $env:JAVA_HOME = $localJava
    }
    $env:JAVA_TOOL_OPTIONS = "$previousJavaOptions `"-Djava.io.tmpdir=$javaScratch`"".Trim()
    & (Join-Path $lab 'gradlew.bat') @GradleArguments
    $status = $LASTEXITCODE
} finally {
    Pop-Location
    $env:GRADLE_USER_HOME = $previousCache
    $env:JAVA_HOME = $previousJava
    $env:JAVA_TOOL_OPTIONS = $previousJavaOptions
}
exit $status
