# Updates the TeaVM version used by the WASM GC build to the newest upstream release
# (konsoletyper/teavm, published on Maven Central). Started by UpdateTeaVM.bat.
#
#   UpdateTeaVM.bat               update to the newest release
#   UpdateTeaVM.bat --check       only report the current and newest version
#   UpdateTeaVM.bat 0.17.0        switch to one specific version (also works as a rollback)
#   UpdateTeaVM.bat --no-verify   edit build.gradle but skip the Gradle check
#
# Only wasm_gc_teavm\build.gradle is changed. The JS build in the repository root stays on its
# own TeaVM version (0.9.2). If the check fails, build.gradle is put back the way it was.

$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

$buildFile = Join-Path $root 'build.gradle'
$backupFile = Join-Path $root 'build.gradle.teavm-backup'
$metadataUrl = $env:TEAVM_METADATA_URL
if (-not $metadataUrl) { $metadataUrl = 'https://repo1.maven.org/maven2/org/teavm/teavm-core/maven-metadata.xml' }
$releasesUrl = 'https://github.com/konsoletyper/teavm/releases'

$checkOnly = $false
$verify = $true
$wanted = ''

foreach ($arg in $args) {
    switch -Regex ($arg) {
        '^(--check|-check)$' { $checkOnly = $true; continue }
        '^(--no-verify|-no-verify)$' { $verify = $false; continue }
        '^(-h|--help)$' {
            Get-Content $PSCommandPath | Select-Object -Skip 1 -First 11 | ForEach-Object { $_ -replace '^# ?', '' }
            exit 0
        }
        '^-' { Write-Host "Unknown option: $arg"; exit 2 }
        default {
            if ($wanted) { Write-Host 'Only one version can be given.'; exit 2 }
            $wanted = $arg
        }
    }
}

if ($wanted -and ($wanted -notmatch '^[0-9]+\.[0-9]+\.[0-9]+(-[A-Za-z0-9.]+)?$')) {
    Write-Host "'$wanted' is not a version number like 0.17.1"
    exit 2
}

if (-not (Test-Path $buildFile)) {
    Write-Host 'Cannot find build.gradle next to this script. Keep UpdateTeaVM.bat in the wasm_gc_teavm folder.'
    exit 1
}

$text = [IO.File]::ReadAllText($buildFile)
$m = [regex]::Match($text, 'id "org\.teavm" version "([^"]*)"')
if (-not $m.Success) {
    Write-Host 'Could not find the TeaVM plugin version in build.gradle.'
    exit 1
}
$current = $m.Groups[1].Value
Write-Host "Current TeaVM version: $current"

$metadata = ''
try {
    if ($metadataUrl -match '^https?://') {
        [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
        $metadata = (Invoke-WebRequest -UseBasicParsing -Uri $metadataUrl -TimeoutSec 30).Content
    } else {
        $metadata = [IO.File]::ReadAllText($metadataUrl)
    }
} catch {
    $metadata = ''
}
if (-not $metadata) {
    Write-Host "Could not download the TeaVM release list from $metadataUrl."
    Write-Host 'Check your internet connection, or allow repo1.maven.org if you are behind a filter.'
    exit 1
}

$latest = [regex]::Match($metadata, '<release>([^<]+)</release>').Groups[1].Value
if (-not $latest) { $latest = [regex]::Match($metadata, '<latest>([^<]+)</latest>').Groups[1].Value }
if (-not $latest) {
    Write-Host 'The release list did not contain a version number.'
    exit 1
}
Write-Host "Newest release:        $latest"

if ($checkOnly) {
    if ($current -eq $latest) {
        Write-Host 'Already up to date.'
    } else {
        Write-Host 'An update is available. Run: UpdateTeaVM.bat'
        Write-Host "Release notes: $releasesUrl"
    }
    exit 0
}

$target = $latest
if ($wanted) {
    $known = [regex]::Matches($metadata, '<version>([^<]+)</version>') | ForEach-Object { $_.Groups[1].Value }
    if ($known -notcontains $wanted) {
        Write-Host "TeaVM $wanted is not in the Maven Central release list."
        exit 1
    }
    $target = $wanted
}

if ($target -eq $current) {
    Write-Host "Already on $current. Nothing to do."
    exit 0
}

Write-Host "Changing TeaVM $current -> $target"

$utf8 = New-Object Text.UTF8Encoding $false
[IO.File]::Copy($buildFile, $backupFile, $true)

function Restore-Build {
    [IO.File]::Copy($backupFile, $buildFile, $true)
    Remove-Item $backupFile -Force -ErrorAction SilentlyContinue
}

$new = $text -replace '(id "org\.teavm" version ")[^"]*(")', ('${1}' + $target + '${2}')
$new = $new -replace '("org\.teavm:teavm-core:)[^"]*(")', ('${1}' + $target + '${2}')
$hits = ([regex]::Matches($new, [regex]::Escape($target))).Count
if ($hits -lt 2) {
    Write-Host 'Could not update both version lines in build.gradle. Nothing was changed.'
    Restore-Build
    exit 1
}
[IO.File]::WriteAllText($buildFile, $new, $utf8)

if (-not $verify) {
    Remove-Item $backupFile -Force -ErrorAction SilentlyContinue
    Write-Host 'Updated build.gradle (not checked). Run: gradlew generateWasmGC copyWasmGCRuntime'
    exit 0
}

Write-Host "Checking that Gradle can download TeaVM $target and that the game still compiles."
Write-Host 'This can take a few minutes the first time...'

$logFile = Join-Path ([IO.Path]::GetTempPath()) 'teavm-update.log'
$ErrorActionPreference = 'Continue'
& (Join-Path $root 'gradlew.bat') --refresh-dependencies compileJava *> $logFile
$code = $LASTEXITCODE
$ErrorActionPreference = 'Stop'

if ($code -eq 0) {
    Remove-Item $logFile, $backupFile -Force -ErrorAction SilentlyContinue
    Write-Host ''
    Write-Host "TeaVM is now $target."
    Write-Host 'Next: build the client the way you normally do (the full build is the real test).'
    Write-Host "If that build fails, go back with: UpdateTeaVM.bat $current"
    Write-Host "Release notes: $releasesUrl"
    exit 0
}

Restore-Build
Write-Host ''
Write-Host "The check failed, so build.gradle was put back to TeaVM $current."
Write-Host 'Last lines of the Gradle output:'
Get-Content $logFile -Tail 25
Remove-Item $logFile -Force -ErrorAction SilentlyContinue
exit 1
