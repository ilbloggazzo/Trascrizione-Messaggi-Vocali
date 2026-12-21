@echo off
setlocal
cd /d "%~dp0"
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0PREPARA-APK-PUBBLICO.ps1"
set "RC=%ERRORLEVEL%"
if not "%RC%"=="0" echo Procedura interrotta. Codice: %RC%
pause
exit /b %RC%
