@echo off
chcp 65001 >nul
rem ===========================================================================
rem  SO2Boost — сборка под Windows (MSVC, Visual Studio Build Tools 2019/2022)
rem  Запускать из "x64 Native Tools Command Prompt for VS".
rem  Результат: build\so2boost.exe
rem ===========================================================================
setlocal
cd /d "%~dp0\.."

if not exist build mkdir build

echo [1/3] Компиляция ресурсов...
rc /nologo /i src /i assets /fo build\app.res src\app.rc
if errorlevel 1 goto :err

echo [2/3] Компиляция и линковка...
cl /nologo /std:c++17 /O2 /EHsc /W3 /utf-8 /DUNICODE /D_UNICODE /I src ^
   src\main.cpp src\gui.cpp src\cli.cpp src\ops.cpp src\ldplayer.cpp src\util_win.cpp ^
   build\app.res /Fe:build\so2boost.exe /Fo:build\ ^
   /link /SUBSYSTEM:WINDOWS user32.lib gdi32.lib comctl32.lib comdlg32.lib shell32.lib advapi32.lib psapi.lib
if errorlevel 1 goto :err

echo [3/3] Готово: build\so2boost.exe
exit /b 0

:err
echo ОШИБКА сборки.
exit /b 1
