// ldplayer.h — обёртка над ldconsole.exe (LDPlayer 14 / 9).
#pragma once

#include <string>
#include <vector>

#include "core.h"
#include "util_win.h"

namespace so2 {

// Официальный пакет Standoff 2 в Google Play / LD Store.
inline const wchar_t* const kStandoffPackage = L"com.axlebolt.standoff2";

// Ищет ldconsole.exe: переменная окружения, PATH, реестр, стандартные папки,
// затем быстрый обход дисков (глубина 3). Возвращает пустую строку, если не найден.
std::wstring find_ldconsole();

// Папка эмулятора (где лежит ldconsole.exe).
std::wstring emulator_root(const std::wstring& ldconsole);

// Список экземпляров (ldconsole list2). Пустой вектор при ошибке.
std::vector<Instance> list_instances(const std::wstring& ldconsole, bool* ok = nullptr,
                                     std::string* raw_out = nullptr);

bool instance_running(const std::wstring& ldconsole, int index);
bool launch_instance(const std::wstring& ldconsole, int index, std::string* log = nullptr);
bool quit_instance(const std::wstring& ldconsole, int index, std::string* log = nullptr);
bool run_app(const std::wstring& ldconsole, int index, const std::wstring& package,
             std::string* log = nullptr);
bool install_app(const std::wstring& ldconsole, int index, const std::wstring& apk_path,
                 std::string* log = nullptr);

// Применяет профиль через `ldconsole modify`. В log попадает вывод команды.
bool modify_instance(const std::wstring& ldconsole, int index, const Profile& profile,
                     std::string* log = nullptr);

// --- adb -----------------------------------------------------------------
// Путь к adb.exe рядом с ldconsole.exe (или пустая строка).
std::wstring find_adb(const std::wstring& ldconsole);
// Порт adb для экземпляра: официальная формула 5555 + index*2;
// LDPlayer также слушает 5554 + index*2, проверяем оба.
std::vector<int> adb_ports_for(int index);
// Проверяет, установлен ли пакет в экземпляре (через adb, с таймаутом).
// Возвращает: 1 — установлен, 0 — нет, -1 — не удалось проверить.
int package_installed(const std::wstring& adb_exe, int index, const std::wstring& package);

// --- графика Windows -----------------------------------------------------
// Прописывает GpuPreference=2 (высокопроизводительная GPU) для exe-файлов
// эмулятора в HKCU\Software\Microsoft\DirectX\UserGpuPreferences.
// Возвращает количество добавленных/обновлённых записей.
int set_high_performance_gpu(const std::vector<std::wstring>& exe_paths);

// Кандидаты путей процессов эмулятора: из запущенных экземпляров + рядом с ldconsole.
std::vector<std::wstring> emulator_gpu_candidates(const std::wstring& ldconsole,
                                                  const std::vector<Instance>& insts);

}  // namespace so2
