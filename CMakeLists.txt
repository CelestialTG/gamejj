cmake_minimum_required(VERSION 3.16)
project(so2boost VERSION 1.0.0 LANGUAGES CXX)

# SO2Boost — ускорение Standoff 2 в LDPlayer 14 (Windows, C++17, Win32 API).
# Сборка:
#   cmake -S . -B build-cmake -A x64
#   cmake --build build-cmake --config Release
# Результат: build-cmake/Release/so2boost.exe

if(NOT WIN32)
    message(FATAL_ERROR "so2boost — программа для Windows. Используйте scripts/build_cross_zig.sh для кросс-сборки.")
endif()

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

if(MSVC)
    enable_language(RC)
endif()

include_directories(src assets)

add_executable(so2boost WIN32
    src/main.cpp
    src/gui.cpp
    src/cli.cpp
    src/ops.cpp
    src/ldplayer.cpp
    src/util_win.cpp
    src/app.rc
)

target_compile_definitions(so2boost PRIVATE UNICODE _UNICODE)
target_compile_options(so2boost PRIVATE
    $<$<CXX_COMPILER_ID:MSVC>:/W3 /O2 /EHsc /utf-8>
    $<$<NOT:$<CXX_COMPILER_ID:MSVC>>:-Wall -Wextra -O2 -fno-exceptions>
)
target_link_libraries(so2boost PRIVATE user32 gdi32 comctl32 comdlg32 shell32 advapi32)

if(MINGW)
    target_link_options(so2boost PRIVATE -municode -mwindows -static -static-libgcc -static-libstdc++)
endif()

# Портируемое ядро и его тесты (обычный консольный g++/clang/msvc, независимо от Windows API)
option(SO2BOOST_TESTS "Собирать юнит-тесты ядра" ON)
if(SO2BOOST_TESTS)
    enable_testing()
    add_executable(test_core tests/test_core.cpp)
    target_include_directories(test_core PRIVATE src)
    set_target_properties(test_core PROPERTIES CXX_STANDARD 17)
    add_test(NAME core COMMAND test_core)
endif()
