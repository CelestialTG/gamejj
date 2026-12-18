@echo off
chcp 65001 >nul
rem ===========================================================================
rem  SO2Boost — сборка под Windows через MinGW-w64 (x86_64-w64-mingw32-g++)
rem  Требуется установленный MinGW-w64 (например MSYS2: pacman -S mingw-w64-x86_64-gcc)
rem  Результат: build\so2boost.exe
rem ===========================================================================
setlocal
cd /d "%~dp0\.."

if not exist build mkdir build

where x86_64-w64-mingw32-g++ >nul 2>nul
if errorlevel 1 (
  echo Не найден x86_64-w64-mingw32-g++. Установите MinGW-w64 или соберите через build_windows.bat / build_cross_zig.sh
  exit /b 1
)

echo [1/2] Ресурсы...
x86_64-w64-mingw32-windres -I src -I assets src\app.rc -O coff -o build\app.res
if errorlevel 1 goto :err

echo [2/2] Компиляция...
x86_64-w64-mingw32-g++ -std=c++17 -O2 -DUNICODE -D_UNICODE -fno-exceptions -Wall -Wextra -I src ^
   -municode -mwindows ^
   src\main.cpp src\gui.cpp src\cli.cpp src\ops.cpp src\ldplayer.cpp src\util_win.cpp build\app.res ^
   -lcomctl32 -lgdi32 -lcomdlg32 -lshell32 -ladvapi32 -lpsapi ^
   -static -static-libgcc -static-libstdc++ -o build\so2boost.exe
if errorlevel 1 goto :err

echo Готово: build\so2boost.exe
exit /b 0

:err
echo ОШИБКА сборки.
exit /b 1
