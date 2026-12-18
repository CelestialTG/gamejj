// util_win.h — небольшие Win32-утилиты для SO2Boost:
// запуск консольных программ с захватом вывода, конвертация строк,
// работа с файлами/реестром, информация о железе.
#pragma once

#ifndef WIN32_LEAN_AND_MEAN
#define WIN32_LEAN_AND_MEAN
#endif
#ifndef NOMINMAX
#define NOMINMAX
#endif

#include <windows.h>

#include <string>
#include <vector>

namespace so2 {

// --- строки ------------------------------------------------------------
std::wstring utf8_to_wide(const std::string& s);
std::string wide_to_utf8(const std::wstring& s);
std::string ansi_to_utf8(const std::string& s);  // CP_ACP -> UTF-8
std::wstring quote_arg(const std::wstring& s);  // корректное экранирование аргумента

// --- файлы -------------------------------------------------------------
std::string exe_dir_utf8();
std::wstring exe_dir_wide();
std::string exe_path_utf8();
bool file_exists(const std::wstring& path);
bool dir_exists(const std::wstring& path);
bool read_file(const std::wstring& path, std::string& out);    // байты как есть
bool write_file(const std::wstring& path, const std::string& data);
std::vector<std::wstring> list_exe_files(const std::wstring& dir, int max_depth);

// --- процессы ----------------------------------------------------------
// Запускает командную строку без окна, собирает stdout+stderr.
// Возвращает false, только если процесс не удалось создать.
// timed_out = true, если процесс пришлось завершить по таймауту.
bool run_capture(const std::wstring& cmdline, std::string& output, DWORD& exit_code,
                 DWORD timeout_ms = 30000, bool* timed_out = nullptr);

// Запуск без ожидания вывода (вывод отбрасывается).
bool run_wait(const std::wstring& cmdline, DWORD& exit_code, DWORD timeout_ms = 30000,
              bool* timed_out = nullptr);

// Запуск процесса без ожидания завершения (например, открыть папку).
bool shell_open(const std::wstring& target);

// Путь к исполняемому файлу процесса по PID.
bool process_image_path(DWORD pid, std::wstring& out);
bool set_process_priority(DWORD pid, DWORD priority_class);
bool process_alive(DWORD pid);

// --- железо ------------------------------------------------------------
unsigned host_logical_cores();
unsigned long long host_ram_mb();

// --- реестр ------------------------------------------------------------
bool reg_get_string(HKEY root, const std::wstring& subkey, const std::wstring& name,
                    std::wstring& out);
bool reg_set_string(HKEY root, const std::wstring& subkey, const std::wstring& name,
                    const std::wstring& value);
bool reg_delete_value(HKEY root, const std::wstring& subkey, const std::wstring& name);

}  // namespace so2
