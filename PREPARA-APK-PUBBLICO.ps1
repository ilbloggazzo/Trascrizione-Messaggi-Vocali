$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$env:VOCALTEXT_PUBLIC_RELEASE = '1'
$env:VOCALTEXT_VULKAN = '0'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
function Check-Exit($message) { if ($LASTEXITCODE -ne 0) { throw $message } }
$asset = Join-Path $PSScriptRoot 'app\src\main\assets\licenses'
New-Item -ItemType Directory -Force $asset | Out-Null
Copy-Item -LiteralPath 'LICENSE' -Destination (Join-Path $asset 'VocalText.txt') -Force
Invoke-WebRequest -UseBasicParsing -Uri 'https://raw.githubusercontent.com/ggml-org/whisper.cpp/v1.7.6/LICENSE' -OutFile (Join-Path $asset 'whisper.cpp.txt')
Invoke-WebRequest -UseBasicParsing -Uri 'https://raw.githubusercontent.com/openai/whisper/main/LICENSE' -OutFile (Join-Path $asset 'OpenAI-Whisper.txt')
# Some ggml snapshots include their own license. If available, retain it too.
try { Invoke-WebRequest -UseBasicParsing -Uri 'https://raw.githubusercontent.com/ggml-org/whisper.cpp/v1.7.6/ggml/LICENSE' -OutFile (Join-Path $asset 'ggml.txt') } catch { if ($_.Exception.Response -and [int]$_.Exception.Response.StatusCode -eq 404) { Write-Host 'No separate ggml/LICENSE in pinned archive; using upstream top-level license.' } else { throw } }
foreach ($f in Get-ChildItem -LiteralPath $asset -File) { if ((Get-Content -LiteralPath $f.FullName -Raw) -notmatch 'Permission is hereby granted') { throw "Invalid license: $($f.Name)" } }
& (Join-Path $PSScriptRoot 'COMPILA.ps1')
$tools = Join-Path $env:VT_RESOLVED_SDK 'build-tools\35.0.0'
$zipalign = Join-Path $tools 'zipalign.exe'
$signer = Join-Path $tools 'apksigner.bat'
$keytool = Join-Path $env:JAVA_HOME 'bin\keytool.exe'
foreach ($f in @($zipalign,$signer,$keytool)) { if (-not (Test-Path -LiteralPath $f)) { throw "Tool missing: $f" } }
$keys = Join-Path $env:LOCALAPPDATA 'VocalTextSigning'
New-Item -ItemType Directory -Force $keys | Out-Null
$key = Join-Path $keys 'vocaltext-release.p12'
if (-not (Test-Path -LiteralPath $key)) {
    Write-Host 'Creazione chiave di firma RELEASE dedicata. Scegli una password e conservala.' -ForegroundColor Yellow
    & $keytool -genkeypair -v -storetype PKCS12 -keystore $key -alias vocaltext -keyalg RSA -keysize 3072 -validity 10000 -dname 'CN=VocalText, O=ilbloggazzo'
    Check-Exit 'Creazione chiave non riuscita.'
}
$dist = Join-Path $PSScriptRoot 'dist'
New-Item -ItemType Directory -Force $dist | Out-Null
$unsigned = Join-Path $PSScriptRoot 'app\build\outputs\apk\release\app-release-unsigned.apk'
$aligned = Join-Path $dist 'aligned-unsigned.tmp.apk'
$apk = Join-Path $dist 'Trascrizione-Messaggi-Vocali-1.2.1-beta01.apk'
& $zipalign -P 16 -f 4 $unsigned $aligned
Check-Exit 'zipalign non riuscito.'
Write-Host 'Inserisci la password della chiave di firma (non viene salvata nello script).'
& $signer sign --ks $key --ks-key-alias vocaltext --out $apk $aligned
Check-Exit 'Firma APK non riuscita.'
& $signer verify --verbose --print-certs $apk
Check-Exit 'Verifica firma APK non riuscita.'
& $zipalign -c -P 16 4 $apk
Check-Exit 'Verifica allineamento APK non riuscita.'
Remove-Item -LiteralPath $aligned -Force
$hash = (Get-FileHash -LiteralPath $apk -Algorithm SHA256).Hash.ToLowerInvariant()
"$hash  $([IO.Path]::GetFileName($apk))" | Set-Content -LiteralPath (Join-Path $dist 'SHA256SUMS.txt') -Encoding ASCII
Write-Host "APK pubblico firmato: $apk" -ForegroundColor Green
Write-Host "CONSERVA una copia sicura della chiave fuori dal repository: $key" -ForegroundColor Yellow
Write-Host 'Prova questo APK su un dispositivo di test prima di pubblicare. Una chiave diversa dalla debug impedisce la normale installazione sopra la vecchia app. Non disinstallare senza salvare i dati.' -ForegroundColor Yellow
Write-Host 'Poi avvia PUBBLICA-SU-GITHUB.bat.'
