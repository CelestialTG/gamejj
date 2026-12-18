// main.cpp — точка входа SO2Boost.
// Если аргументы начинаются с "--cli" или "--version", программа работает
// в консольном режиме (вывод в stdout), иначе открывает окно GUI.
#include <windows.h>

#include <shellapi.h>

#include <string>
#include <vector>

#include "gui.h"
#include "resource.h"
#include "util_win.h"

static bool attach_parent_console() {
    if (AttachConsole(ATTACH_PARENT_PROCESS)) {
        FILE* f = nullptr;
        freopen_s(&f, "CONOUT$", "w", stdout);
        freopen_s(&f, "CONOUT$", "w", stderr);
        freopen_s(&f, "CONIN$", "r", stdin);
        SetConsoleOutputCP(CP_UTF8);
        return true;
    }
    // Запуск из проводника без консоли: создаём своё окно консоли.
    if (AllocConsole()) {
        FILE* f = nullptr;
        freopen_s(&f, "CONOUT$", "w", stdout);
        freopen_s(&f, "CONOUT$", "w", stderr);
        SetConsoleOutputCP(CP_UTF8);
        return true;
    }
    return false;
}

// Возвращает true, если нужно запустить CLI-режим.
static bool parse_cli_flag(int& argc, wchar_t**& argv) {
    int n = 0;
    LPWSTR* args = CommandLineToArgvW(GetCommandLineW(), &n);
    if (!args) return false;
    bool cli = false;
    for (int i = 1; i < n; ++i) {
        const std::wstring a = args[i];
        if (a == L"--cli" || a == L"--version" || a == L"--help" || a == L"-h" || a == L"/?" ||
            a == L"detect" || a == L"boost" || a == L"profiles" || a == L"help") {
            cli = true;
            break;
        }
    }
    argc = n;
    argv = args;
    return cli;
}

int WINAPI wWinMain(HINSTANCE hinst, HINSTANCE, PWSTR, int show_cmd) {
    int argc = 0;
    wchar_t** argv = nullptr;
    if (parse_cli_flag(argc, argv)) {
        // Убираем "--cli" из argv, чтобы CLI-парсер его не видел.
        std::vector<wchar_t*> filtered;
        filtered.push_back(argv[0]);
        bool removed_cli = false;
        for (int i = 1; i < argc; ++i) {
            if (!removed_cli && std::wstring(argv[i]) == L"--cli") {
                removed_cli = true;
                continue;
            }
            filtered.push_back(argv[i]);
        }
        filtered.push_back(nullptr);
        int new_argc = static_cast<int>(filtered.size()) - 1;
        const bool has_version = new_argc >= 1 && std::wstring(filtered[1]) == L"--version";
        attach_parent_console();
        int rc = 0;
        if (has_version) {
            std::printf("SO2Boost 1.0.0\n");
        } else {
            rc = so2::run_cli(new_argc, filtered.data());
        }
        if (argv) LocalFree(argv);
        std::fflush(stdout);
        return rc;
    }
    if (argv) LocalFree(argv);
    return so2::run_gui(hinst, show_cmd);
}
