# Updates the TeaVM version used by the WASM GC build. Started by UpdateTeaVM.bat.
#
#   UpdateTeaVM.bat               update to the newest release (Maven Central)
#   UpdateTeaVM.bat --dev         update to the newest development build, made from the latest
#                                 TeaVM commits (teavm.org/maven/repository)
#   UpdateTeaVM.bat --check       only report the current and newest version (add --dev for dev builds)
#   UpdateTeaVM.bat 0.17.0        switch to one specific version, also works as a rollback
#   UpdateTeaVM.bat 0.18.0-dev-3  switch to one specific development build
#   UpdateTeaVM.bat --no-verify   edit the Gradle files but skip the Gradle check
#
# Only wasm_gc_teavm\build.gradle and settings.gradle are changed. The JS build in the repository
# root stays on its own TeaVM version (0.9.2). Development builds are newer than releases but less
# stable. If the check fails, both files are put back the way they were.

$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

$buildFile = Join-Path $root 'build.gradle'
$settingsFile = Join-Path $root 'settings.gradle'
$backupBuild = Join-Path $root 'build.gradle.teavm-backup'
$backupSettings = Join-Path $root 'settings.gradle.teavm-backup'

$releaseMetadataUrl = $env:TEAVM_METADATA_URL
if (-not $releaseMetadataUrl) { $releaseMetadataUrl = 'https://repo1.maven.org/maven2/org/teavm/teavm-core/maven-metadata.xml' }
$devMetadataUrl = $env:TEAVM_DEV_METADATA_URL
if (-not $devMetadataUrl) { $devMetadataUrl = 'https://teavm.org/maven/repository/org/teavm/teavm-core/maven-metadata.xml' }
$devRepoUrl = 'https://teavm.org/maven/repository/'
$devMarker = 'teavm-dev-repo--UpdateTeaVM'
$devRepoLine = 'maven { url "' + $devRepoUrl + '" } // ' + $devMarker
$releasesUrl = 'https://github.com/konsoletyper/teavm/releases'

$checkOnly = $false
$verify = $true
$dev = $false
$wanted = ''

foreach ($arg in $args) {
    switch -Regex ($arg) {
        '^(--check|-check)$' { $checkOnly = $true; continue }
        '^(--no-verify|-no-verify)$' { $verify = $false; continue }
        '^(--dev|-dev)$' { $dev = $true; continue }
        '^(-h|--help)$' {
            Get-Content $PSCommandPath | Select-Object -Skip 1 -First 14 | ForEach-Object { $_ -replace '^# ?', '' }
            exit 0
        }
        '^-' { Write-Host "Unknown option: $arg (try --help)"; exit 2 }
        default {
            if ($wanted) { Write-Host 'Only one version can be given.'; exit 2 }
            $wanted = $arg
        }
    }
}

if ($wanted) {
    if ($wanted -notmatch '^[0-9]+\.[0-9]+\.[0-9]+(-[A-Za-z0-9.-]+)?$') {
        Write-Host "'$wanted' is not a version number like 0.17.1 or 0.18.0-dev-3"
        exit 2
    }
    # a development build name always means the development repository
    if ($wanted -match '-dev-') { $dev = $true }
}

if ($dev) {
    $metadataUrl = $devMetadataUrl
    $kind = 'development build'
} else {
    $metadataUrl = $releaseMetadataUrl
    $kind = 'release'
}

foreach ($f in @($buildFile, $settingsFile)) {
    if (-not (Test-Path $f)) {
        Write-Host "Cannot find $(Split-Path -Leaf $f) next to this script. Keep UpdateTeaVM.bat in the wasm_gc_teavm folder."
        exit 1
    }
}

$buildText = [IO.File]::ReadAllText($buildFile)
$settingsText = [IO.File]::ReadAllText($settingsFile)
$m = [regex]::Match($buildText, 'id "org\.teavm" version "([^"]*)"')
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
    Write-Host "Could not download the TeaVM $kind list from $metadataUrl."
    Write-Host 'Check your internet connection, or allow the site if you are behind a filter.'
    exit 1
}

$latest = [regex]::Match($metadata, '<release>([^<]+)</release>').Groups[1].Value
if (-not $latest) { $latest = [regex]::Match($metadata, '<latest>([^<]+)</latest>').Groups[1].Value }
if (-not $latest) {
    Write-Host "The $kind list did not contain a version number."
    exit 1
}
Write-Host "Newest ${kind}: $latest"

if ($checkOnly) {
    if ($current -eq $latest) {
        Write-Host 'Already up to date.'
    } elseif ($dev) {
        Write-Host 'An update is available. Run: UpdateTeaVM.bat --dev'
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
        Write-Host "TeaVM $wanted is not in the $kind list."
        exit 1
    }
    $target = $wanted
}

if ($target -eq $current) {
    Write-Host "Already on $current. Nothing to do."
    exit 0
}

Write-Host "Changing TeaVM $current -> $target"
if ($dev) { Write-Host 'Note: development builds are newer than releases but less stable.' }

$utf8 = New-Object Text.UTF8Encoding $false
[IO.File]::Copy($buildFile, $backupBuild, $true)
[IO.File]::Copy($settingsFile, $backupSettings, $true)

function Restore-Build {
    [IO.File]::Copy($backupBuild, $buildFile, $true)
    [IO.File]::Copy($backupSettings, $settingsFile, $true)
    Remove-Item $backupBuild, $backupSettings -Force -ErrorAction SilentlyContinue
}

# build.gradle: new version in both places, then the development repository added or removed
$markerLine = '(?m)^[^\r\n]*' + [regex]::Escape($devMarker) + '[^\r\n]*\r?\n'
$newBuild = $buildText -replace '(id "org\.teavm" version ")[^"]*(")', ('${1}' + $target + '${2}')
$newBuild = $newBuild -replace '("org\.teavm:teavm-core:)[^"]*(")', ('${1}' + $target + '${2}')
$newBuild = [regex]::Replace($newBuild, $markerLine, '')
if ($dev) {
    $rx = New-Object Text.RegularExpressions.Regex('^([ \t]*)(mavenCentral\(\)[ \t]*)(\r?)$', 'Multiline')
    $newBuild = $rx.Replace($newBuild, ('${1}${2}${3}' + "`n" + '${1}' + $devRepoLine + '${3}'), 1)
}

# settings.gradle: the Gradle plugin itself is downloaded through pluginManagement
$newSettings = [regex]::Replace($settingsText, $markerLine, '')
if ($dev) {
    $rx = New-Object Text.RegularExpressions.Regex('^([ \t]*)(gradlePluginPortal\(\)[ \t]*)(\r?)$', 'Multiline')
    $newSettings = $rx.Replace($newSettings, ('${1}' + $devRepoLine + '${3}' + "`n" + '${1}${2}${3}'), 1)
}

# Everything must have landed, otherwise the build would mix two versions or miss the repository.
$hits = ([regex]::Matches($newBuild, [regex]::Escape($target))).Count
if ($hits -lt 2) {
    Write-Host 'Could not update both version lines in build.gradle. Nothing was changed.'
    Restore-Build
    exit 1
}
if ($dev -and (($newBuild -notmatch [regex]::Escape($devMarker)) -or ($newSettings -notmatch [regex]::Escape($devMarker)))) {
    Write-Host 'Could not add the development repository to build.gradle and settings.gradle. Nothing was changed.'
    Restore-Build
    exit 1
}
[IO.File]::WriteAllText($buildFile, $newBuild, $utf8)
[IO.File]::WriteAllText($settingsFile, $newSettings, $utf8)

if (-not $verify) {
    Remove-Item $backupBuild, $backupSettings -Force -ErrorAction SilentlyContinue
    Write-Host 'Updated build.gradle and settings.gradle (not checked). Run: gradlew generateWasmGC copyWasmGCRuntime'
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
    Remove-Item $logFile, $backupBuild, $backupSettings -Force -ErrorAction SilentlyContinue
    Write-Host ''
    Write-Host "TeaVM is now $target."
    Write-Host 'Next: build the client the way you normally do (the full build is the real test).'
    Write-Host "If that build fails, go back with: UpdateTeaVM.bat $current"
    if (-not $dev) { Write-Host "Release notes: $releasesUrl" }
    exit 0
}

Restore-Build
Write-Host ''
Write-Host "The check failed, so the Gradle files were put back to TeaVM $current."
Write-Host 'Last lines of the Gradle output:'
Get-Content $logFile -Tail 25
Remove-Item $logFile -Force -ErrorAction SilentlyContinue
exit 1
