$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$repo = 'ilbloggazzo/Trascrizione-Messaggi-Vocali'
$tag = 'v1.2.1-beta01'
$apk = Join-Path $PSScriptRoot 'dist\Trascrizione-Messaggi-Vocali-1.2.1-beta01.apk'
$hashfile = Join-Path $PSScriptRoot 'dist\SHA256SUMS.txt'
function Check-Exit($message) { if ($LASTEXITCODE -ne 0) { throw $message } }
if (-not (Test-Path -LiteralPath $apk) -or -not (Test-Path -LiteralPath $hashfile)) { throw 'Esegui prima PREPARA-APK-PUBBLICO.bat.' }
$expected = ((Get-Content -LiteralPath $hashfile -Raw).Trim() -split '\s+')[0]
if ((Get-FileHash -LiteralPath $apk -Algorithm SHA256).Hash -ine $expected) { throw 'Hash APK diverso da quello verificato. Ricompila.' }
if ((Read-Host 'Hai collaudato questo APK CPU firmato e vuoi pubblicare sorgenti e APK come beta PUBBLICA con licenza MIT? [S/N]') -notmatch '^(s|si|y|yes)$') { Write-Host 'Pubblicazione annullata.'; exit 0 }
function Find-Gh {
    $cmd = Get-Command gh.exe -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    foreach ($f in @("$env:ProgramFiles\GitHub CLI\gh.exe", "$env:LOCALAPPDATA\Programs\GitHub CLI\gh.exe")) { if (Test-Path -LiteralPath $f) { return $f } }
}
$gh = Find-Gh
if (-not $gh) {
    if ((Read-Host 'GitHub CLI non trovato. Installarlo con winget? [S/N]') -notmatch '^(s|si|y|yes)$') { throw 'Installazione annullata.' }
    & winget install --id GitHub.cli --exact --source winget --accept-source-agreements --accept-package-agreements
    Check-Exit 'Installazione GitHub CLI non riuscita.'
    $env:Path += ';' + [Environment]::GetEnvironmentVariable('Path','Machine') + ';' + [Environment]::GetEnvironmentVariable('Path','User')
    $gh = Find-Gh
    if (-not $gh) { throw 'GitHub CLI non trovato dopo installazione: riavvia questo BAT.' }
}
if (-not (Get-Command git.exe -ErrorAction SilentlyContinue)) {
    foreach ($g in @("$env:ProgramFiles\Git\cmd", "${env:ProgramFiles(x86)}\Git\cmd", "$env:LOCALAPPDATA\Programs\Git\cmd")) { if (Test-Path (Join-Path $g 'git.exe')) { $env:Path = "$g;$env:Path"; break } }
}
if (-not (Get-Command git.exe -ErrorAction SilentlyContinue)) { throw 'Git non trovato.' }
& $gh auth status --hostname github.com
if ($LASTEXITCODE -ne 0) { & $gh auth login --hostname github.com --web --git-protocol https; Check-Exit 'Accesso GitHub non riuscito.' }
$login = & $gh api user --jq '.login'
Check-Exit 'Impossibile verificare account GitHub.'
if ($login.Trim() -ne 'ilbloggazzo') { throw "Account attivo diverso da ilbloggazzo: $login. Cambia account in GitHub CLI prima di pubblicare." }
& $gh auth setup-git --hostname github.com
Check-Exit 'Configurazione Git non riuscita.'
# Never overwrite an existing repository, including a partial upload from a previous run.
$old = $ErrorActionPreference; $ErrorActionPreference = 'Continue'
& $gh repo view $repo --json nameWithOwner 2>$null | Out-Null
$exists = $LASTEXITCODE -eq 0
$ErrorActionPreference = $old
if ($exists) { throw "Il repository $repo esiste gia. Nessuna sovrascrittura: verifica la pubblicazione precedente." }
$stage = Join-Path $env:TEMP ('VocalText-publish-' + [Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Force $stage | Out-Null
# Copy only reviewed source and documentation, not local configuration, logs, APKs or keys.
$files = @('README.md','LICENSE','PRIVACY.md','CHANGELOG.md','THIRD_PARTY_NOTICES.md','RELEASE-NOTES.md','.gitignore','build.gradle','settings.gradle','gradle.properties','version.example.json','COMPILA.ps1','COMPILA.bat','COMPILA-VULKAN-SPERIMENTALE.bat','PREPARA-APK-PUBBLICO.ps1','PREPARA-APK-PUBBLICO.bat','PUBBLICA-SU-GITHUB.ps1','PUBBLICA-SU-GITHUB.bat')
foreach ($f in $files) { Copy-Item -LiteralPath (Join-Path $PSScriptRoot $f) -Destination (Join-Path $stage $f) }
New-Item -ItemType Directory -Force (Join-Path $stage 'app\src\main') | Out-Null
Copy-Item -LiteralPath 'app\build.gradle' -Destination (Join-Path $stage 'app\build.gradle')
foreach ($d in @('cpp','java','res','assets')) { if (Test-Path -LiteralPath "app\src\main\$d") { Copy-Item -LiteralPath "app\src\main\$d" -Destination (Join-Path $stage "app\src\main\$d") -Recurse } }
Copy-Item -LiteralPath 'app\src\main\AndroidManifest.xml' -Destination (Join-Path $stage 'app\src\main\AndroidManifest.xml')
Copy-Item -LiteralPath 'docs' -Destination (Join-Path $stage 'docs') -Recurse
Copy-Item -LiteralPath '.github' -Destination (Join-Path $stage '.github') -Recurse
Set-Location $stage
& git init -b main; Check-Exit 'git init non riuscito.'
& git config user.name 'ilbloggazzo'; Check-Exit 'git config non riuscito.'
& git config user.email '105022136+ilbloggazzo@users.noreply.github.com'; Check-Exit 'git config non riuscito.'
& git add --all; Check-Exit 'git add non riuscito.'
$tracked = @(& git diff --cached --name-only); Check-Exit 'Controllo file non riuscito.'
if ($tracked | Where-Object { $_ -match '(?i)(^|/)(local\.properties|\.env[^/]*|dist|\.gradle|\.cxx)(/|$)|\.(jks|keystore|p12|pfx|pem|key|pk8|apk|aab|bin|log)$' }) { throw 'File locale o sensibile rilevato: pubblicazione bloccata.' }
& git commit -m 'Initial public beta 1.2.1'; Check-Exit 'Commit non riuscito.'
& $gh repo create $repo --public --description 'Trascrizione offline di messaggi vocali in italiano per Android. No ads, no account.' --source . --remote origin --push
Check-Exit "Creazione/push non riuscito. Copia di lavoro conservata in $stage"
& $gh release create $tag $apk $hashfile --repo $repo --target main --title '1.2.1 Beta - Minimal UI' --notes-file (Join-Path $PSScriptRoot 'RELEASE-NOTES.md') --prerelease
Check-Exit "Repository creato ma release non completata. Verifica https://github.com/$repo/releases"
& $gh release view $tag --repo $repo --json url,isPrerelease,assets
Check-Exit 'Verifica release non riuscita.'
Write-Host "Pubblicazione completata: https://github.com/$repo" -ForegroundColor Green
Start-Process "https://github.com/$repo/releases/tag/$tag"
