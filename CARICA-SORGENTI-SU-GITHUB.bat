@echo off
cd /d "%~dp0"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0PUBBLICA-SU-GITHUB.ps1" -SourcesOnly
if errorlevel 1 echo Caricamento non riuscito. Controlla il messaggio.
pause
