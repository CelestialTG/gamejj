// ops.cpp — реализация сценариев буста.
#include "ops.h"

#include <algorithm>
#include <cstdio>

namespace so2 {

// GUID «Высокая производительность» в Windows (встроенная схема).
static const wchar_t* kHighPerfGuid = L"8c5e7fda-e8bf-4a96-9a85-a6e23a8c635c";

std::wstring active_power_plan_guid() {
    std::string out;
    DWORD code = 0;
    if (!run_capture(L"powercfg /getactivescheme", out, code, 5000)) return std::wstring();
    // Вывод: "Power Scheme GUID: 381b4222-...  (Balanced)"
    const size_t pos = out.find("GUID:");
    if (pos == std::string::npos) return std::wstring();
    size_t a = pos + 5;
    while (a < out.size() && out[a] == ' ') ++a;
    const size_t b = out.find_first_of(" \r\n\t", a);
    const std::string g = out.substr(a, b == std::string::npos ? std::string::npos : b - a);
    return utf8_to_wide(g);
}

bool enable_high_performance_power_plan(std::wstring* active_name) {
    DWORD code = 0;
    bool timed_out = false;
    // Сначала пробуем включить встроенную схему по GUID.
    std::string out;
    run_capture(std::wstring(L"powercfg /setactive ") + kHighPerfGuid, out, code, 5000, &timed_out);
    if (code == 0) {
        if (active_name) *active_name = kHighPerfGuid;
        return true;
    }

    // Если схемы нет (ноутбуки/OEM), ищем существующую по названию и дублируем встроенную.
    out.clear();
    if (run_capture(L"powercfg /list", out, code, 5000)) {
        // Ищем строку с "High performance" / "Высокая производительность".
        std::string lower = to_lower(out);
        size_t search = 0;
        while (true) {
            const size_t hp = lower.find("high performance", search);
            const size_t ru = lower.find("high perf", search);
            size_t hit = std::string::npos;
            if (hp != std::string::npos) hit = hp;
            if (ru != std::string::npos && (hit == std::string::npos || ru < hit)) hit = ru;
            if (hit == std::string::npos) break;
            const size_t line_start = out.rfind('\n', hit);
            const size_t ls = line_start == std::string::npos ? 0 : line_start + 1;
            const size_t gpos = lower.find("guid:", ls);
            if (gpos != std::string::npos && gpos < hit) {
                const size_t a = lower.find_first_not_of(' ', gpos + 5);
                const size_t b = lower.find_first_of(" \r\n\t", a);
                const std::string guid = out.substr(a, b - a);
                if (run_capture(L"powercfg /setactive " + utf8_to_wide(guid), out, code, 5000) && code == 0) {
                    if (active_name) *active_name = utf8_to_wide(guid);
                    return true;
                }
            }
            search = hit + 1;
        }
    }

    // Схема отсутствует — дублируем встроенную высокопроизводительную.
    std::string dup;
    if (run_capture(std::wstring(L"powercfg /duplicatescheme ") + kHighPerfGuid, dup, code, 5000) &&
        code == 0) {
        const size_t pos = dup.find("GUID:");
        if (pos != std::string::npos) {
            size_t a = pos + 5;
            while (a < dup.size() && dup[a] == ' ') ++a;
            const size_t b = dup.find_first_of(" \r\n\t", a);
            const std::string guid = dup.substr(a, b - a);
            if (run_capture(L"powercfg /setactive " + utf8_to_wide(guid), out, code, 5000) && code == 0) {
                if (active_name) *active_name = utf8_to_wide(guid);
                return true;
            }
        }
    }
    return false;
}

bool wait_running(const std::wstring& ldconsole, int index, bool want, int timeout_sec, const LogFn& log) {
    (void)log;
    const DWORD start = GetTickCount();
    const DWORD timeout = static_cast<DWORD>(std::max(1, timeout_sec)) * 1000;
    for (;;) {
        bool ok = false;
        std::vector<Instance> insts = list_instances(ldconsole, &ok);
        bool found = false;
        bool running = false;
        for (const auto& in : insts) {
            if (in.index == index) {
                found = true;
                running = in.running;
                break;
            }
        }
        if (ok && found && running == want) return true;
        if (ok && !want && !found) return true;  // экземпляра нет — считаем остановленным
        if (GetTickCount() - start > timeout) return false;
        Sleep(700);
    }
}

static std::string fmt_inst(const Instance& in) {
    char buf[256];
    std::snprintf(buf, sizeof(buf), "#%d %s (%dx%d dpi %d, pid %lu, vm %lu)", in.index, in.title.c_str(),
                  in.width, in.height, in.dpi, in.pid, in.vbox_pid);
    return buf;
}

std::vector<std::string> describe_running_instances(const std::vector<Instance>& insts) {
    std::vector<std::string> out;
    for (const auto& in : insts) {
        if (in.running) out.push_back(fmt_inst(in));
    }
    return out;
}

static void add_priority_boost(const std::vector<Instance>& insts, const LogFn& log) {
    for (const auto& in : insts) {
        if (!in.running) continue;
        for (DWORD pid : {in.pid, in.vbox_pid}) {
            if (pid == 0) continue;
            if (set_process_priority(pid, HIGH_PRIORITY_CLASS)) {
                log("  высокий приоритет CPU: PID " + std::to_string(pid));
            }
        }
    }
}

bool apply_boost(const BoostOptions& o, const LogFn& log) {
    if (o.ldconsole.empty()) {
        log("ОШИБКА: ldconsole.exe не найден. Укажите папку LDPlayer 14 в настройках.");
        return false;
    }
    const std::wstring lc = quote_arg(o.ldconsole);
    const int idx = o.index;
    log("LDPlayer: " + wide_to_utf8(o.ldconsole));
    log("Экземпляр: #" + std::to_string(idx) + ", профиль: " + (o.profile.name.empty() ? "custom" : o.profile.name));

    // 1) Проверяем, что индекс существует.
    bool list_ok = false;
    std::vector<Instance> insts = list_instances(o.ldconsole, &list_ok);
    if (!list_ok) {
        log("ОШИБКА: не удалось выполнить ldconsole list2.");
        return false;
    }
    const Instance* target = nullptr;
    for (const auto& in : insts) {
        if (in.index == idx) target = &in;
    }
    if (!target) {
        log("ОШИБКА: экземпляр #" + std::to_string(idx) + " не найден в списке ldconsole.");
        if (!insts.empty()) {
            log("Доступные экземпляры:");
            for (const auto& in : insts) log("  " + fmt_inst(in));
        }
        return false;
    }
    log("До: " + fmt_inst(*target));

    // 2) Применяем профиль (ldconsole modify). Изменения вступают в силу
    //    только после полного перезапуска экземпляра.
    const std::string margs = build_modify_args(idx, o.profile);
    bool modified_ok = true;
    bool need_restart = false;
    if (!margs.empty()) {
        const bool already_running = target->running;
        if (already_running && !o.restart) {
            log("ПРОПУЩЕНО: профиль не применён, т.к. эмулятор запущен, а перезапуск отключён.");
            modified_ok = false;
        } else {
            if (already_running) {
                log("Закрываю эмулятор для применения настроек...");
                std::string qlog;
                quit_instance(o.ldconsole, idx, &qlog);
                if (!wait_running(o.ldconsole, idx, false, 25, log)) {
                    log("ПРЕДУПРЕЖДЕНИЕ: экземпляр не закрылся за 25 с, продолжаю.");
                } else {
                    need_restart = true;
                }
            }
            std::string mlog;
            modified_ok = modify_instance(o.ldconsole, idx, o.profile, &mlog);
            const std::string m = trim(mlog);
            if (!modified_ok || (!m.empty() && m.find("error") != std::string::npos)) {
                log("ПРЕДУПРЕЖДЕНИЕ: ldconsole modify вернул ошибку: " + m);
            } else {
                log("Профиль применён: " + margs);
            }
            need_restart = true;
        }
    }

    // 3) GPU-предпочтение Windows: высокопроизводительный адаптер для процессов эмулятора.
    if (o.gpu_pref) {
        std::vector<std::wstring> cands = emulator_gpu_candidates(o.ldconsole, insts);
        const int changed = set_high_performance_gpu(cands);
        if (changed > 0) {
            log("GPU: высокопроизводительный адаптер назначен для " + std::to_string(changed) + " exe.");
        } else {
            log("GPU: предпочтение уже установлено или exe эмулятора не найдены (не критично).");
        }
    }

    // 4) Схема питания Windows.
    if (o.power_plan) {
        if (enable_high_performance_power_plan(nullptr)) {
            log("Питание: включена схема «Высокая производительность».");
        } else {
            log("Питание: не удалось переключить схему (не критично).");
        }
    }

    // 5) Запуск эмулятора при необходимости.
    if (need_restart || !target->running) {
        log("Запускаю эмулятор #" + std::to_string(idx) + "...");
        std::string llog;
        if (!launch_instance(o.ldconsole, idx, &llog)) {
            log("ОШИБКА: ldconsole launch не выполнился.");
            return false;
        }
        if (!wait_running(o.ldconsole, idx, true, o.start_timeout_sec, log)) {
            log("ОШИБКА: эмулятор не запустился за " + std::to_string(o.start_timeout_sec) + " с.");
            return false;
        }
        log("Эмулятор запущен.");
    } else {
        log("Эмулятор уже запущен.");
    }

    // Обновляем список после запуска.
    bool ok2 = false;
    insts = list_instances(o.ldconsole, &ok2);
    for (const auto& in : insts) {
        if (in.index == idx) {
            log("После: " + fmt_inst(in));
            break;
        }
    }

    // 6) Установка APK (если указан) и запуск Standoff 2.
    if (!o.apk.empty()) {
        log("Устанавливаю APK: " + wide_to_utf8(o.apk));
        std::string ilog;
        if (install_app(o.ldconsole, idx, o.apk, &ilog)) {
            log("APK установлен.");
        } else {
            log("ПРЕДУПРЕЖДЕНИЕ: не удалось установить APK: " + trim(ilog));
        }
    }

    if (o.start_game) {
        bool need_install_hint = false;
        const std::wstring adb = find_adb(o.ldconsole);
        if (!o.apk.empty()) {
            // только что установили — сразу запускаем
        } else if (!adb.empty()) {
            const int st = package_installed(adb, idx, kStandoffPackage);
            if (st == 0) {
                need_install_hint = true;
                log("Standoff 2 (com.axlebolt.standoff2) не установлен в экземпляре #" + std::to_string(idx) + ".");
                log("Установите игру в LD Store / Google Play или укажите APK-файл. Эмулятор оставлен открытым.");
            }
        }
        if (!need_install_hint) {
            log("Запускаю Standoff 2...");
            std::string rlog;
            if (run_app(o.ldconsole, idx, kStandoffPackage, &rlog)) {
                log("Команда запуска Standoff 2 отправлена.");
            } else {
                log("ПРЕДУПРЕЖДЕНИЕ: runapp вернул ошибку: " + trim(rlog));
            }
        }
    }

    // 7) Приоритет процессов эмулятора.
    if (o.high_priority) {
        add_priority_boost(insts, log);
    }

    log(modified_ok ? "ГОТОВО. Буст применён." : "ЗАВЕРШЕНО С ЗАМЕЧАНИЯМИ.");
    return modified_ok;
}

}  // namespace so2
