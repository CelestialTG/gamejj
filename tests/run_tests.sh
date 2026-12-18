#!/usr/bin/env bash
# Юнит-тесты портируемого ядра (Linux/macOS/Windows+MinGW, обычный g++/clang).
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p build
CXX="${CXX:-g++}"
"$CXX" -std=c++17 -Wall -Wextra -O2 tests/test_core.cpp -o build/test_core
./build/test_core
