// ops.h — сценарии буста: применить профиль к экземпляру LDPlayer,
// перезапустить эмулятор, запустить Standoff 2, выставить GPU-предпочтение
// и приоритеты процессов.
#pragma once

#include <functional>
#include <string>
#include <vector>

#include "core.h"
#include "ldplayer.h"

namespace so2 {

using LogFn = std::function<void(const std::string&)>;

struct BoostOptions {
    std::wstring ldconsole;   // путь к ldconsole.exe
    int index = 0;            // индекс экземпляра
    Profile profile;          // что применить (cpu/memory/resolution; 0 = не менять)
    bool restart = true;      // перезапустить эмулятор после modify
    bool start_game = false;  // запустить Standoff 2 после старта эмулятора
    bool gpu_pref = true;     // высокопроизводительная GPU в настройках Windows
    bool high_priority = true;  // высокий приоритет CPU процессам эмулятора
    bool power_plan = false;  // переключить схему питания Windows на высокую производительность
    std::wstring apk;         // если задан — установить перед запуском игры
    int start_timeout_sec = 120;
};

// Ждёт, пока состояние running у экземпляра не станет equals want.
// Возвращает true, если дождались.
bool wait_running(const std::wstring& ldconsole, int index, bool want, int timeout_sec,
                  const LogFn& log);

// Полный сценарий буста. Возвращает true, если основные шаги удались.
bool apply_boost(const BoostOptions& o, const LogFn& log);

// Включить схему питания «Высокая производительность» (если доступна).
bool enable_high_performance_power_plan(std::wstring* active_name = nullptr);

// Текущая активная схема питания (GUID строкой).
std::wstring active_power_plan_guid();

// Собрать список всех запущенных процессов эмулятора (pid + имя) для лога.
std::vector<std::string> describe_running_instances(const std::vector<Instance>& insts);

}  // namespace so2
