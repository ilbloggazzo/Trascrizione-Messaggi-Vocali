@echo off
setlocal EnableExtensions DisableDelayedExpansion
set "VOCALTEXT_PUBLIC_RELEASE=0"
title VocalText - Fix Vulkan 4 (Android API 31 linker)
cd /d "%~dp0"
set "VT_SOURCE=%CD%"
set "APK=Trascrizione-Messaggi-Vocali-1.4.3-beta01-Vulkan.apk"
if not exist "%VT_SOURCE%\COMPILA.ps1" goto wrongfolder
if not exist "%VT_SOURCE%\app\src\main\cpp\CMakeLists.txt" goto wrongfolder

echo [1/4] Ricerca strumenti gia installati...
if defined VULKAN_SDK if exist "%VULKAN_SDK%\Bin\glslc.exe" goto sdkready
set "VULKAN_SDK="
if exist "C:\VulkanSDK\1.4.363.0\Bin\glslc.exe" set "VULKAN_SDK=C:\VulkanSDK\1.4.363.0"
if defined VULKAN_SDK goto sdkready
for /f "usebackq delims=" %%V in (`powershell.exe -NoProfile -Command "$p=@([Environment]::GetEnvironmentVariable('VULKAN_SDK','User'),[Environment]::GetEnvironmentVariable('VULKAN_SDK','Machine')); foreach($r in @('C:\VulkanSDK',($env:ProgramFiles+'\VulkanSDK'),($env:LOCALAPPDATA+'\VulkanSDK'))){if(Test-Path -LiteralPath $r){$p+=@(Get-ChildItem -LiteralPath $r -Directory -ErrorAction SilentlyContinue | Sort-Object Name -Descending | Select-Object -ExpandProperty FullName)}}; foreach($d in $p){if($d -and (Test-Path -LiteralPath (Join-Path $d 'Bin\glslc.exe'))){$d;break}}"`) do set "VULKAN_SDK=%%V"
if not defined VULKAN_SDK goto missing
:sdkready
set "PATH=%VULKAN_SDK%\Bin;%PATH%"
"%VULKAN_SDK%\Bin\glslc.exe" --version
if errorlevel 1 goto missing
set "VSWHERE=%ProgramFiles(x86)%\Microsoft Visual Studio\Installer\vswhere.exe"
set "VSROOT="
if not exist "%VSWHERE%" goto missing
for /f "usebackq delims=" %%V in (`"%VSWHERE%" -latest -products * -requires Microsoft.VisualStudio.Component.VC.Tools.x86.x64 -property installationPath`) do set "VSROOT=%%V"
if not defined VSROOT goto missing
call "%VSROOT%\VC\Auxiliary\Build\vcvars64.bat"
if errorlevel 1 goto missing
set "VT_HOST_CL="
for /f "delims=" %%V in ('where cl.exe 2^>nul') do if not defined VT_HOST_CL set "VT_HOST_CL=%%V"
if not defined VT_HOST_CL goto missing
set "VT_HOST_CL=%VT_HOST_CL:\=/%"
if not defined WindowsSdkDir goto missing
echo Compilatore host: %VT_HOST_CL%

echo.
echo [2/4] Creazione copia di lavoro con percorso breve...
set "VT_WORK=%SystemDrive%\vt%RANDOM%%RANDOM%"
if exist "%VT_WORK%" goto failed
mkdir "%VT_WORK%" 2>nul
if exist "%VT_WORK%\" goto stage
set "VT_WORK=%USERPROFILE%\vt%RANDOM%%RANDOM%"
if exist "%VT_WORK%" goto failed
mkdir "%VT_WORK%" 2>nul
if not exist "%VT_WORK%\" goto failed
:stage
echo Cartella di lavoro: %VT_WORK%
powershell.exe -NoProfile -Command "$ErrorActionPreference='Stop'; $s=$env:VT_SOURCE; $d=$env:VT_WORK; foreach($f in @('COMPILA.ps1','build.gradle','settings.gradle','gradle.properties')){Copy-Item -LiteralPath (Join-Path $s $f) -Destination $d -ErrorAction Stop}; New-Item -ItemType Directory -Path (Join-Path $d 'app') -Force | Out-Null; Copy-Item -LiteralPath (Join-Path $s 'app\build.gradle') -Destination (Join-Path $d 'app'); Copy-Item -LiteralPath (Join-Path $s 'app\src') -Destination (Join-Path $d 'app\src') -Recurse; if(Test-Path -LiteralPath (Join-Path $s 'local.properties')){Copy-Item -LiteralPath (Join-Path $s 'local.properties') -Destination $d}"
if errorlevel 1 goto failed

echo.
echo [3/4] Configurazione CMake host, intestazioni e Android API 31...
rem Change only the staged Gradle project, never the CPU project.
powershell.exe -NoProfile -Command "$ErrorActionPreference='Stop'; $p=Join-Path $env:VT_WORK 'app\build.gradle'; $t=[IO.File]::ReadAllText($p); $rx='(?m)^(\s*minSdk\s+)29(\s*)$'; if([regex]::Matches($t,$rx).Count -ne 1){throw 'minSdk 29 non trovato nel progetto originale'}; $t=[regex]::Replace($t,$rx,'${1}31${2}'); [IO.File]::WriteAllText($p,$t,(New-Object System.Text.UTF8Encoding($false))); Write-Host 'Variante Vulkan: minSdk 31 (Android 12). Variante CPU invariata.'"
if errorlevel 1 goto failed
set "VT_CPP=%VT_WORK%\app\src\main\cpp"
> "%VT_CPP%\host-windows.cmake" echo set(CMAKE_C_COMPILER "$ENV{VT_HOST_CL}" CACHE FILEPATH "" FORCE)
>> "%VT_CPP%\host-windows.cmake" echo set(CMAKE_CXX_COMPILER "$ENV{VT_HOST_CL}" CACHE FILEPATH "" FORCE)
powershell.exe -NoProfile -Command "$ErrorActionPreference='Stop'; $p=Join-Path $env:VT_CPP 'CMakeLists.txt'; $t=[IO.File]::ReadAllText($p); $anchor='include(FetchContent)'; if(-not $t.Contains($anchor)){throw 'CMakeLists non riconosciuto'}; if($t.Contains('vt_vk_headers')){throw 'Usa il progetto originale 1.4.3'}; $insert=(@('include(FetchContent)','if(VOCALTEXT_VULKAN AND CMAKE_HOST_WIN32 AND ANDROID)','    set(GGML_VULKAN_SHADERS_GEN_TOOLCHAIN @VTQ@${CMAKE_CURRENT_LIST_DIR}/host-windows.cmake@VTQ@ CACHE FILEPATH @VTQ@Host MSVC toolchain@VTQ@ FORCE)','    FetchContent_Declare(vt_vk_headers URL https://github.com/KhronosGroup/Vulkan-Headers/archive/refs/tags/v1.4.313.tar.gz)','    FetchContent_GetProperties(vt_vk_headers)','    if(NOT vt_vk_headers_POPULATED)','        FetchContent_Populate(vt_vk_headers)','    endif()','    set(_vt_vk_include @VTQ@${vt_vk_headers_SOURCE_DIR}/include@VTQ@)','    if(NOT EXISTS @VTQ@${_vt_vk_include}/vulkan/vulkan.hpp@VTQ@ OR NOT EXISTS @VTQ@${_vt_vk_include}/vulkan/vulkan_core.h@VTQ@)','        message(FATAL_ERROR @VTQ@Vulkan-Headers archive is incomplete@VTQ@)','    endif()','    if(NOT ANDROID_ABI STREQUAL @VTQ@arm64-v8a@VTQ@)','        message(FATAL_ERROR @VTQ@VocalText Vulkan fix expects arm64-v8a@VTQ@)','    endif()','    set(_vt_api @VTQ@${ANDROID_PLATFORM_LEVEL}@VTQ@)','    if(NOT _vt_api MATCHES @VTQ@^[0-9]+$@VTQ@ OR _vt_api LESS 31)','        string(REGEX REPLACE @VTQ@^android-@VTQ@ @VTQ@@VTQ@ _vt_api @VTQ@${ANDROID_PLATFORM}@VTQ@)','    endif()','    if(NOT _vt_api MATCHES @VTQ@^[0-9]+$@VTQ@ OR _vt_api LESS 31)','        message(FATAL_ERROR @VTQ@Vulkan requires Android API 31 or newer: ${ANDROID_PLATFORM}@VTQ@)','    endif()','    set(_vt_vk_lib @VTQ@${CMAKE_SYSROOT}/usr/lib/aarch64-linux-android/${_vt_api}/libvulkan.so@VTQ@)','    message(STATUS @VTQ@Android API for Vulkan: ${_vt_api}@VTQ@)','    if(NOT EXISTS @VTQ@${_vt_vk_lib}@VTQ@)','        message(FATAL_ERROR @VTQ@Android Vulkan library missing: ${_vt_vk_lib}@VTQ@)','    endif()','    set(Vulkan_INCLUDE_DIR @VTQ@${_vt_vk_include}@VTQ@ CACHE PATH @VTQ@Khronos Vulkan C and C++ headers@VTQ@ FORCE)','    set(Vulkan_LIBRARY @VTQ@${_vt_vk_lib}@VTQ@ CACHE FILEPATH @VTQ@Android Vulkan loader@VTQ@ FORCE)','    message(STATUS @VTQ@VocalText Vulkan headers: ${Vulkan_INCLUDE_DIR}@VTQ@)','    message(STATUS @VTQ@VocalText Android Vulkan library: ${Vulkan_LIBRARY}@VTQ@)','endif()') -join [Environment]::NewLine).Replace('@VTQ@',[string][char]34); [IO.File]::WriteAllText($p,$t.Replace($anchor,$insert),(New-Object System.Text.UTF8Encoding($false)))"
if errorlevel 1 goto failed
echo CMake aggiornato solo nella copia di lavoro.
echo Vulkan-Headers 1.4.313; collegamento alla libreria Android API 31.
echo La funzione vkResetQueryPool non e disponibile nelle librerie Android API 29.

echo.
echo [4/4] Compilazione APK Vulkan...
echo Il progetto originale e l'APK CPU rimarranno invariati.
set "VOCALTEXT_VULKAN=1"
cd /d "%VT_WORK%"
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%VT_WORK%\COMPILA.ps1"
set "RC=%ERRORLEVEL%"
if exist "%VT_WORK%\errore-compilazione.txt" copy /y "%VT_WORK%\errore-compilazione.txt" "%VT_SOURCE%\errore-compilazione-vulkan.txt" >nul
if not "%RC%"=="0" goto failed
if not exist "%VT_WORK%\%APK%" goto failed
copy /y "%VT_WORK%\%APK%" "%VT_SOURCE%\%APK%" >nul
if errorlevel 1 goto failed
echo.
echo APK Vulkan pronto: "%VT_SOURCE%\%APK%"
echo Cartella di lavoro conservata: "%VT_WORK%"
explorer.exe /select,"%VT_SOURCE%\%APK%"
pause
exit /b 0

:wrongfolder
echo Metti questo BAT nella cartella VocalText 1.4.3 accanto a COMPILA.ps1.
pause
exit /b 1
:missing
echo Impossibile individuare Vulkan SDK o Visual Studio Build Tools gia installati.
echo Nessun componente verra reinstallato automaticamente.
pause
exit /b 1
:failed
echo.
echo Compilazione non riuscita. Invia errore-compilazione-vulkan.txt dalla cartella originale, se presente.
if defined VT_WORK echo Cartella di lavoro: "%VT_WORK%"
pause
exit /b 1
