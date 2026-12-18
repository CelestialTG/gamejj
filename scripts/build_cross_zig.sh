#!/usr/bin/env bash
# ============================================================================
# SO2Boost — кросс-сборка Windows .exe из Linux/macOS через Zig (llvm-mingw).
#   ./scripts/build_cross_zig.sh            # если zig в PATH
#   ZIG=/path/to/zig ./scripts/build_cross_zig.sh
# Результат: build/so2boost.exe (x86_64, Windows GUI, UCRT, без внешних DLL)
# ============================================================================
set -euo pipefail
cd "$(dirname "$0")/.."
ROOT="$PWD"
ZIG="${ZIG:-zig}"

mkdir -p build

echo "[1/3] Ресурсы (иконка, манифест, версия)..."
"$ZIG" rc /i src /i assets /fo build/app.res src/app.rc

echo "[2/3] Компиляция C++ (x86_64-windows-gnu, UCRT)..."
"$ZIG" c++ -target x86_64-windows-gnu \
  -std=c++17 -O2 -DUNICODE -D_UNICODE -fno-exceptions -Wall -Wextra \
  -I src -municode -Wl,--subsystem,windows \
  src/main.cpp src/gui.cpp src/cli.cpp src/ops.cpp src/ldplayer.cpp src/util_win.cpp \
  build/app.res \
  -lcomctl32 -lgdi32 -lcomdlg32 -lshell32 -ladvapi32 -lpsapi \
  -o build/so2boost.exe

echo "[3/3] Готово: $ROOT/build/so2boost.exe"
ls -la build/so2boost.exe
