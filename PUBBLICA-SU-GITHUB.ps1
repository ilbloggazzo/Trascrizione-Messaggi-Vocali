param([switch]$SourcesOnly)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$repo = 'ilbloggazzo/Trascrizione-Messaggi-Vocali'
$tag = 'v1.4.0-beta01'
$apk = Join-Path $PSScriptRoot 'dist\Trascrizione-Messaggi-Vocali-1.4.0-beta01.apk'
$hashfile = Join-Path $PSScriptRoot 'dist\SHA256SUMS.txt'
function Check-Exit($message) { if ($LASTEXITCODE -ne 0) { throw $message } }
if (!$SourcesOnly) {
if (!(Test-Path -LiteralPath $apk) -or !(Test-Path -LiteralPath $hashfile)) { throw 'Esegui prima PREPARA-APK-PUBBLICO.bat.' }
$expected = ((Get-Content -LiteralPath $hashfile -Raw).Trim() -split '\s+')[0]
if ((Get-FileHash -LiteralPath $apk -Algorithm SHA256).Hash -ine $expected) { throw 'Hash APK non valido. Ricompila.' }
if ((Read-Host 'Hai provato questo APK CPU firmato e vuoi pubblicare la beta 1.4.0 su GitHub? [S/N]') -notmatch '^(s|si|y|yes)$') { Write-Host 'Pubblicazione annullata.'; exit 0 }
} else {
    Write-Host 'Caricamento dei soli sorgenti 1.4.0; nessun APK o release verra creato.'
}
$ghcmd = Get-Command gh.exe -ErrorAction SilentlyContinue
$gh = if ($ghcmd) { $ghcmd.Source } else { Join-Path $env:ProgramFiles 'GitHub CLI\gh.exe' }
if (!(Test-Path -LiteralPath $gh)) { throw 'GitHub CLI non trovato. Installa GitHub CLI sul PC gia utilizzato per la pubblicazione precedente.' }
if (!(Get-Command git.exe -ErrorAction SilentlyContinue)) {
    foreach ($g in @("$env:ProgramFiles\Git\cmd", "${env:ProgramFiles(x86)}\Git\cmd", "$env:LOCALAPPDATA\Programs\Git\cmd")) { if (Test-Path (Join-Path $g 'git.exe')) { $env:Path = "$g;$env:Path"; break } }
}
if (!(Get-Command git.exe -ErrorAction SilentlyContinue)) { throw 'Git non trovato.' }
& $gh auth status --hostname github.com; Check-Exit 'Accedi con gh auth login prima di pubblicare.'
$login = & $gh api user --jq '.login'; Check-Exit 'Verifica account fallita.'
if ($login.Trim() -ne 'ilbloggazzo') { throw 'Account GitHub diverso da ilbloggazzo.' }
& $gh auth setup-git --hostname github.com; Check-Exit 'Configurazione Git non riuscita.'
$releases = & $gh api "repos/$repo/releases?per_page=100"; Check-Exit 'Impossibile leggere le release esistenti.'
if (($releases | ConvertFrom-Json) | Where-Object { $_.tag_name -eq $tag }) { throw 'Release 1.4.0 gia presente. Nessuna sovrascrittura.' }
$stage = Join-Path $env:TEMP ('VocalText-publish-' + [Guid]::NewGuid().ToString('N'))
& git clone --single-branch --branch main "https://github.com/$repo.git" $stage; Check-Exit 'Clone del repository esistente non riuscito.'
# Preserve the live README preview section and all other remote files outside our reviewed allowlist.
$remoteReadme = Get-Content -LiteralPath (Join-Path $stage 'README.md') -Raw -Encoding UTF8
$preview = [regex]::Match($remoteReadme,'(?ms)^## Anteprime dell.app / App previews\r?\n.*?(?=^## Italiano\r?$)')
if (!$preview.Success) { throw 'Sezione anteprime non trovata: nessuna modifica al repository. Verifica README.' }
$allowed = @(Get-Content -LiteralPath (Join-Path $PSScriptRoot 'FILES-PUBBLICAZIONE.txt') -Encoding UTF8 | Where-Object { $_.Trim() })
foreach ($f in $allowed) {
    if ($f -match '(^|/)\.\.?(/|$)|[:\\]|(^|/)(local\.properties|\.env[^/]*|dist|\.gradle|\.cxx|build)(/|$)|\.(jks|keystore|p12|pfx|pem|key|pk8|apk|aab|bin|log)$') { throw "File non consentito: $f" }
    $from = Join-Path $PSScriptRoot $f; $to = Join-Path $stage $f
    if (!(Test-Path -LiteralPath $from -PathType Leaf)) { throw "File sorgente mancante: $f" }
    New-Item -ItemType Directory -Force (Split-Path $to) | Out-Null
    Copy-Item -LiteralPath $from -Destination $to -Force
}
$newReadme = Get-Content -LiteralPath (Join-Path $stage 'README.md') -Raw -Encoding UTF8
$newReadme = [regex]::Replace($newReadme,'(?m)^> \*\*Versione 1\.4\.0-beta01[^\r\n]*\r?\n\r?\n','')
if (!$SourcesOnly) { $newReadme = $newReadme.Replace('releases/tag/v1.2.1-beta01','releases') } else { $newReadme = $newReadme.Replace('**Sviluppata da Stefano Bruno**', "**Sviluppata da Stefano Bruno**`r`n`r`n**Sorgenti 1.4.0 Beta disponibili; APK in attesa di collaudo e pubblicazione.**") }
$newReadme = $newReadme.Replace('## Italiano',($preview.Value.TrimEnd()+"`r`n`r`n## Italiano"))
[IO.File]::WriteAllText((Join-Path $stage 'README.md'),$newReadme,(New-Object System.Text.UTF8Encoding($false)))
$cl = Join-Path $stage 'CHANGELOG.md'
$clText = Get-Content -LiteralPath $cl -Raw -Encoding UTF8
if ($SourcesOnly) { $clText = $clText.Replace('Smart Assistant (test locale)','Smart Assistant (sorgenti beta; APK in attesa)') } else { $clText = $clText.Replace('Smart Assistant (test locale)','Smart Assistant (pre-release)') }
[IO.File]::WriteAllText($cl,$clText,(New-Object System.Text.UTF8Encoding($false)))
Set-Location $stage
& git config user.name 'ilbloggazzo'; Check-Exit 'git config fallita.'
& git config user.email '105022136+ilbloggazzo@users.noreply.github.com'; Check-Exit 'git config fallita.'
& git add --all; Check-Exit 'git add fallito.'
$changed = @(& git diff --cached --name-only); Check-Exit 'Verifica file fallita.'
foreach ($f in $changed) { if ($allowed -notcontains $f) { throw "File non previsto: $f" } }
if ($changed.Count -gt 0) { & git commit -m '1.4.0 beta - Smart Assistant and developer credit'; Check-Exit 'Commit non riuscito.' }
$head = & git rev-parse HEAD; Check-Exit 'Commit non trovato.'
& git push origin main; Check-Exit "Push non riuscito (nessuna forzatura). Copia: $stage"
if ($SourcesOnly) { Write-Host "Sorgenti aggiornati: https://github.com/$repo" -ForegroundColor Green; Start-Process "https://github.com/$repo"; exit 0 }
& $gh release create $tag $apk $hashfile --repo $repo --target $head.Trim() --title '1.4.0 Beta - Smart Assistant' --notes-file (Join-Path $PSScriptRoot 'RELEASE-NOTES.md') --prerelease
Check-Exit 'Sorgenti caricati, ma release non completata. Verifica Releases prima di riprovare.'
& $gh release view $tag --repo $repo --json url,isPrerelease,assets; Check-Exit 'Verifica release non riuscita.'
Write-Host "Pubblicazione completata: https://github.com/$repo/releases/tag/$tag" -ForegroundColor Green
Start-Process "https://github.com/$repo/releases/tag/$tag"
