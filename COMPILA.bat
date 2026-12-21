@echo off
setlocal
set "VOCALTEXT_VULKAN=0"
set "VOCALTEXT_PUBLIC_RELEASE=0"
cd /d "%~dp0"
title VocalText - Compilazione APK
if not exist "COMPILA.ps1" (
    echo ERRORE: COMPILA.ps1 non trovato.
    echo Metti questo file nella cartella VocalText, accanto a COMPILA.ps1.
    pause
    exit /b 1
)
set "APKNAME=Trascrizione-Messaggi-Vocali-1.4.3-beta01.apk"
if "%VOCALTEXT_VULKAN%"=="1" set "APKNAME=Trascrizione-Messaggi-Vocali-1.4.3-beta01-Vulkan.apk"
echo Avvio compilazione di VocalText...
echo.
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0COMPILA.ps1"
set "RESULT=%ERRORLEVEL%"
echo.
if not "%RESULT%"=="0" (
    echo Compilazione non riuscita. Codice: %RESULT%
    echo Invia uno screenshot di questa finestra.
) else (
    if exist "%APKNAME%" (
        echo APK pronto nella cartella VocalText.
        explorer.exe /select,"%~dp0%APKNAME%"
    ) else (
        echo ATTENZIONE: APK non trovato.
        set "RESULT=1"
    )
)
echo.
pause
exit /b %RESULT%
