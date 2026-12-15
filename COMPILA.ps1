$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$dir = Join-Path $env:LOCALAPPDATA 'VocalTextBuild'
New-Item -ItemType Directory -Force $dir | Out-Null

function Confirm-Download([string]$message) {
    $answer = Read-Host "$message [S/N]"
    if ($answer -notmatch '^(s|si|y|yes)$') { throw 'Operazione annullata.' }
}
function Get-VerifiedZip([string]$url, [string]$path, [string]$hash) {
    Write-Host "Download: $url" -ForegroundColor Cyan
    Invoke-WebRequest -UseBasicParsing -Uri $url -OutFile $path
    if ((Get-FileHash -LiteralPath $path -Algorithm SHA256).Hash -ine $hash.Trim()) {
        Remove-Item -LiteralPath $path -Force
        throw 'Verifica SHA256 non riuscita.'
    }
}
function Get-Jdk([string]$candidate) {
    if (-not $candidate) { return }
    $candidate = $candidate.Trim('"')
    $java = Join-Path $candidate 'bin\java.exe'
    $javac = Join-Path $candidate 'bin\javac.exe'
    if ((Test-Path -LiteralPath $java) -and (Test-Path -LiteralPath $javac)) {
        $release = Join-Path $candidate 'release'
        if ((Test-Path -LiteralPath $release) -and ((Get-Content -LiteralPath $release -Raw) -match 'JAVA_VERSION="(17|18|19|20|21)(\.|"|-)')) { return $candidate }
    }
}
$jdkCandidates = @($env:JAVA_HOME, (Join-Path $env:ProgramFiles 'Android\Android Studio\jbr'), (Join-Path $env:LOCALAPPDATA 'Programs\Android Studio\jbr'), 'C:\jdk-17', 'C:\jdk-21', 'C:\Java\jdk-17', 'C:\Java\jdk-21')
$javaCmd = Get-Command java.exe -ErrorAction SilentlyContinue
if ($javaCmd) { $jdkCandidates += (Split-Path (Split-Path $javaCmd.Source -Parent) -Parent) }
foreach ($base in @("$env:ProgramFiles\Java", "$env:ProgramFiles\Eclipse Adoptium", "$env:ProgramFiles\Microsoft", "$env:ProgramFiles\Amazon Corretto", "$env:USERPROFILE\.jdks", "$dir\jdk")) {
    if (Test-Path -LiteralPath $base) { $jdkCandidates += @(Get-ChildItem -LiteralPath $base -Directory -ErrorAction SilentlyContinue | ForEach-Object FullName) }
}
$jdk = $null
foreach ($candidate in $jdkCandidates) { $jdk = Get-Jdk $candidate; if ($jdk) { break } }
if (-not $jdk) {
    Confirm-Download 'JDK compatibile non trovato. Scaricare Java 21 (Eclipse Temurin) nella cartella utente?'
    $arch = 'x64'; if ($env:PROCESSOR_ARCHITECTURE -eq 'ARM64') { $arch = 'aarch64' }
    $assets = Invoke-RestMethod -Uri "https://api.adoptium.net/v3/assets/latest/21/hotspot?architecture=$arch&image_type=jdk&os=windows&vendor=eclipse"
    $package = @($assets)[0].binary.package
    if (-not $package.link -or -not $package.checksum) { throw 'Download Java non disponibile.' }
    $zip = Join-Path $dir 'jdk.zip'
    Get-VerifiedZip $package.link $zip $package.checksum
    $jdkDir = Join-Path $dir 'jdk'
    Expand-Archive -LiteralPath $zip -DestinationPath $jdkDir -Force
    Remove-Item -LiteralPath $zip
    foreach ($candidate in (Get-ChildItem -LiteralPath $jdkDir -Directory)) { $jdk = Get-Jdk $candidate.FullName; if ($jdk) { break } }
    if (-not $jdk) { throw 'Java estratto ma non trovato.' }
}
$env:JAVA_HOME = $jdk
$env:Path = "$jdk\bin;$env:Path"
Write-Host "Java: $jdk" -ForegroundColor Green

function Test-Sdk([string]$candidate) {
    if (-not $candidate) { return $false }
    $candidate = $candidate.Trim('"')
    if (-not (Test-Path -LiteralPath $candidate -PathType Container)) { return $false }
    if (Test-Path -LiteralPath (Join-Path $candidate 'platform-tools\adb.exe') -PathType Leaf) { return $true }
    foreach ($pattern in @('platforms\android-*\android.jar','build-tools\*\aapt2.exe','cmdline-tools\*\bin\sdkmanager.bat','ndk\*\source.properties')) {
        if (Get-Item -Path (Join-Path $candidate $pattern) -ErrorAction SilentlyContinue | Select-Object -First 1) { return $true }
    }
    return $false
}
function Read-SdkProperty([string]$file) {
    if (Test-Path -LiteralPath $file -PathType Leaf) {
        $line = Get-Content -LiteralPath $file | Where-Object { $_ -match '^\s*sdk\.dir\s*=' } | Select-Object -First 1
        if ($line) { return (($line -replace '^\s*sdk\.dir\s*=\s*','').Trim().Replace('\:',':').Replace('\\','\')) }
    }
}
$sdkCandidates = @((Read-SdkProperty (Join-Path $PSScriptRoot 'local.properties')), $env:ANDROID_HOME, $env:ANDROID_SDK_ROOT, "$env:LOCALAPPDATA\Android\Sdk", "$env:USERPROFILE\Android\Sdk", "$env:USERPROFILE\android-sdk", 'C:\Android\Sdk', 'C:\AndroidSDK', 'C:\android-sdk', 'C:\SDK', 'D:\Android\Sdk', 'D:\android-sdk')
$adb = Get-Command adb.exe -ErrorAction SilentlyContinue
if ($adb) { $sdkCandidates += (Split-Path (Split-Path $adb.Source -Parent) -Parent) }
$sdk = $null
foreach ($candidate in $sdkCandidates) { if (Test-Sdk $candidate) { $sdk = $candidate.Trim('"'); break } }
function Find-ExistingSdk([string[]]$roots, [int]$maxDepth) {
    $queue = New-Object 'System.Collections.Generic.Queue[object]'
    $seen = New-Object 'System.Collections.Generic.HashSet[string]' ([StringComparer]::OrdinalIgnoreCase)
    foreach ($root in $roots) {
        if ($root -and (Test-Path -LiteralPath $root -PathType Container)) {
            $resolved = (Resolve-Path -LiteralPath $root -ErrorAction SilentlyContinue).Path
            if ($resolved -and $seen.Add($resolved)) { $queue.Enqueue(@{Path=$resolved; Depth=0}) }
        }
    }
    $skip = @('Windows','WinSxS','System Volume Information','$Recycle.Bin','node_modules','.git','.gradle','WinREAgent','Recovery','WindowsApps','Packages')
    $count = 0
    while ($queue.Count -gt 0) {
        $entry = $queue.Dequeue()
        $p = [string]$entry.Path
        $count++
        if (($count % 2000) -eq 0) { Write-Host "Cartelle controllate: $count" -ForegroundColor DarkGray }
        $prop = Read-SdkProperty (Join-Path $p 'local.properties')
        if (Test-Sdk $prop) { return $prop }
        $leaf = Split-Path $p -Leaf
        if ($leaf -match 'sdk|android' -and (Test-Sdk $p)) { return $p }
        if ($leaf -in @('platform-tools','platforms','cmdline-tools','build-tools','ndk')) {
            $parent = Split-Path $p -Parent
            if (Test-Sdk $parent) { return $parent }
        }
        if ($entry.Depth -ge $maxDepth) { continue }
        foreach ($child in (Get-ChildItem -LiteralPath $p -Directory -Force -ErrorAction SilentlyContinue)) {
            if ($child.Name -in $skip -or ($child.Attributes -band [IO.FileAttributes]::ReparsePoint)) { continue }
            if ($seen.Add($child.FullName)) { $queue.Enqueue(@{Path=$child.FullName;Depth=($entry.Depth+1)}) }
        }
    }
}
if (-not $sdk) {
    Write-Host 'Ricerca automatica SDK del progetto FAP e di altre installazioni...' -ForegroundColor Cyan
    $roots = @('C:\GitHub', 'C:\Dev', 'C:\Projects', "$env:USERPROFILE\source", "$env:USERPROFILE\Documents", "$env:USERPROFILE\Desktop", "$env:USERPROFILE\Downloads", "$env:USERPROFILE\AndroidStudioProjects", "$env:LOCALAPPDATA\Android", "$env:USERPROFILE\.android", $env:USERPROFILE)
    $sdk = Find-ExistingSdk $roots 7
}
if (-not $sdk) {
    $answer = Read-Host 'SDK non trovato. Cercarlo anche nei dischi locali (ricerca approfondita)? [S/N]'
    if ($answer -match '^(s|si|y|yes)$') {
        $drives = @([IO.DriveInfo]::GetDrives() | Where-Object { $_.DriveType -eq [IO.DriveType]::Fixed -and $_.IsReady } | ForEach-Object { $_.RootDirectory.FullName })
        $sdk = Find-ExistingSdk $drives 15
    }
}
if (-not $sdk) {
    Write-Host 'SDK non trovato nei percorsi standard.' -ForegroundColor Yellow
    Write-Host 'Se lo hai gia usato per il progetto FAP, puoi inserire il percorso SDK indicato nel suo local.properties.'
    do {
        $custom = Read-Host 'Percorso SDK esistente (INVIO per scaricarlo da Google)'
        if (-not $custom) { break }
        if (Test-Sdk $custom) { $sdk = $custom.Trim('"'); break }
        Write-Host 'Cartella SDK non valida. Riprova.' -ForegroundColor Yellow
    } while ($true)
    if (-not $sdk) {
        Confirm-Download 'Installare Android SDK nella cartella utente? Serviranno diversi GB di spazio.'
        $sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
        New-Item -ItemType Directory -Force $sdk | Out-Null
    }
}
$sdk = (Resolve-Path -LiteralPath $sdk).Path
$env:ANDROID_HOME = $sdk
$env:ANDROID_SDK_ROOT = $sdk
Write-Host "Android SDK: $sdk" -ForegroundColor Green
$packages = [ordered]@{
    'platforms;android-35' = 'platforms\android-35\android.jar'
    'build-tools;34.0.0' = 'build-tools\34.0.0\aapt2.exe'
    'ndk;27.0.12077973' = 'ndk\27.0.12077973\source.properties'
    'cmake;3.22.1' = 'cmake\3.22.1\bin\cmake.exe'
    'platform-tools' = 'platform-tools\adb.exe'
}
if ($env:VOCALTEXT_PUBLIC_RELEASE -eq '1') { $packages['build-tools;35.0.0'] = 'build-tools\35.0.0\zipalign.exe' }
$env:VT_RESOLVED_SDK = $sdk
$missing = @($packages.Keys | Where-Object { -not (Test-Path -LiteralPath (Join-Path $sdk $packages[$_])) })
if ($missing.Count -gt 0) {
    Write-Host ('Componenti mancanti: ' + ($missing -join ', ')) -ForegroundColor Yellow
    Confirm-Download 'Scaricare i componenti SDK mancanti dal repository ufficiale Google?'
    $manager = Join-Path $sdk 'cmdline-tools\latest\bin\sdkmanager.bat'
    if (-not (Test-Path -LiteralPath $manager)) {
        $toolsDir = Join-Path $sdk 'cmdline-tools'
        if (Test-Path -LiteralPath $toolsDir) {
            $other = Get-ChildItem -LiteralPath $toolsDir -Directory | Sort-Object Name -Descending | Where-Object { Test-Path -LiteralPath (Join-Path $_.FullName 'bin\sdkmanager.bat') } | Select-Object -First 1
            if ($other) { $manager = Join-Path $other.FullName 'bin\sdkmanager.bat' }
        }
    }
    if (-not (Test-Path -LiteralPath $manager)) {
        $zip = Join-Path $dir 'android-cli.zip'
        Get-VerifiedZip 'https://dl.google.com/android/repository/commandlinetools-win-15859902_latest.zip' $zip '90ae805d20434428bffcb699c290860f19bb5f66a67e6b330067e3de801fb04a'
        $temp = Join-Path $dir ('cli-' + [Guid]::NewGuid().ToString('N'))
        Expand-Archive -LiteralPath $zip -DestinationPath $temp
        $toolsDir = Join-Path $sdk 'cmdline-tools'
        New-Item -ItemType Directory -Force $toolsDir | Out-Null
        $dest = Join-Path $toolsDir 'vocaltext-tools'
        if (Test-Path -LiteralPath $dest) { $dest = Join-Path $toolsDir ('vocaltext-' + [Guid]::NewGuid().ToString('N')) }
        Move-Item -LiteralPath (Join-Path $temp 'cmdline-tools') -Destination $dest
        Remove-Item -LiteralPath $temp -Recurse -Force
        Remove-Item -LiteralPath $zip
        $manager = Join-Path $dest 'bin\sdkmanager.bat'
    }
    Write-Host 'Licenze Android SDK: leggi e rispondi y se accetti.' -ForegroundColor Cyan
    & $manager "--sdk_root=$sdk" --licenses
    if ($LASTEXITCODE -ne 0) { throw 'Verifica licenze SDK non riuscita.' }
    & $manager "--sdk_root=$sdk" --install @missing
    if ($LASTEXITCODE -ne 0) { throw 'Installazione componenti SDK non riuscita.' }
    foreach ($name in $missing) { if (-not (Test-Path -LiteralPath (Join-Path $sdk $packages[$name]))) { throw "Componente SDK mancante: $name" } }
}
# Scrive solo il percorso locale del progetto; non cambia le impostazioni di Windows.
$local = Join-Path $PSScriptRoot 'local.properties'
$others = @(); if (Test-Path -LiteralPath $local) { $others = @(Get-Content -LiteralPath $local | Where-Object { $_ -notmatch '^\s*sdk\.dir\s*=' }) }
$escaped = $sdk.Replace('\','/').Replace(':','\:')
# Java properties encoding: escape non-ASCII characters, if present.
$escaped = [regex]::Replace($escaped, '[^\u0020-\u007E]', { param($m) '\u{0:x4}' -f [int][char]$m.Value })
@($others + "sdk.dir=$escaped") | Set-Content -LiteralPath $local -Encoding ASCII

$gradle = Join-Path $dir 'gradle-8.9\bin\gradle.bat'
if (-not (Test-Path -LiteralPath $gradle)) {
    $zip = Join-Path $dir 'gradle-8.9-bin.zip'
    $url = 'https://services.gradle.org/distributions/gradle-8.9-bin.zip'
    $expected = (Invoke-RestMethod "$url.sha256").Trim()
    Get-VerifiedZip $url $zip $expected
    Expand-Archive -LiteralPath $zip -DestinationPath $dir -Force
    Remove-Item -LiteralPath $zip
}
# Git is required by the pinned Whisper/ggml CMake build.
if (-not (Get-Command git.exe -ErrorAction SilentlyContinue)) {
    foreach ($g in @("$env:ProgramFiles\Git\cmd", "${env:ProgramFiles(x86)}\Git\cmd", "$env:LOCALAPPDATA\Programs\Git\cmd", "$env:LOCALAPPDATA\Git\cmd")) {
        if (Test-Path (Join-Path $g 'git.exe')) { $env:Path = "$g;$env:Path"; break }
    }
}
if (-not (Get-Command git.exe -ErrorAction SilentlyContinue)) { throw 'Git non trovato. Installalo da https://git-scm.com/download/win e riavvia.' }
& git --version
Write-Host 'Compilazione APK VocalText...' -ForegroundColor Cyan
$log = Join-Path $PSScriptRoot 'errore-compilazione.txt'
$oldPreference = $ErrorActionPreference
$ErrorActionPreference = 'Continue'
$task = ':app:assembleDebug'
if ($env:VOCALTEXT_PUBLIC_RELEASE -eq '1') { $task = ':app:assembleRelease' }
& $gradle $task --no-daemon --console=plain --stacktrace 2>&1 | Tee-Object -FilePath $log
$buildExit = $LASTEXITCODE
$ErrorActionPreference = $oldPreference
if ($buildExit -ne 0) { throw 'Compilazione non riuscita. Copia il messaggio di errore.' }
if ($env:VOCALTEXT_PUBLIC_RELEASE -eq '1') {
    $unsigned = Join-Path $PSScriptRoot 'app\build\outputs\apk\release\app-release-unsigned.apk'
    if (-not (Test-Path -LiteralPath $unsigned)) { throw 'APK release non firmato non trovato.' }
    Write-Host "APK release non firmato: $unsigned" -ForegroundColor Green
    return
}
$apk = Join-Path $PSScriptRoot 'app\build\outputs\apk\debug\app-debug.apk'
$apkName = 'Trascrizione-Messaggi-Vocali-1.2.1-beta01.apk'
if ($env:VOCALTEXT_VULKAN -eq '1') { $apkName = 'Trascrizione-Messaggi-Vocali-1.2.1-beta01-Vulkan.apk' }
Copy-Item -LiteralPath $apk -Destination (Join-Path $PSScriptRoot $apkName) -Force
Write-Host "APK pronto: $PSScriptRoot\$apkName" -ForegroundColor Green
