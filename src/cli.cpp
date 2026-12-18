// cli.cpp — консольный режим: so2boost.exe --cli [команда] [опции]
// Полезен для ярлыков/скриптов и для диагностики без GUI.
#include <windows.h>

#include <cstdio>
#include <string>
#include <vector>

#include "gui.h"
#include "ldplayer.h"
#include "ops.h"

namespace so2 {
namespace {

void out(const std::string& s) { std::fwrite((s + "\n").c_str(), 1, s.size() + 1, stdout); }

void print_usage() {
    out("SO2Boost CLI — оптимизация LDPlayer 14 под Standoff 2\n");
    out("Использование:");
    out("  so2boost.exe --cli detect                     найти LDPlayer и показать экземпляры");
    out("  so2boost.exe --cli profiles                   показать профили");
    out("  so2boost.exe --cli boost [опции]              применить буст");
    out("Опции boost:");
    out("  --ldconsole <путь>     путь к ldconsole.exe (иначе автопоиск)");
    out("  --index <N>            индекс экземпляра (по умолчанию 0)");
    out("  --profile <имя>        auto|fps|balanced|quality|weak (по умолчанию auto)");
    out("  --cpu <1-4>            переопределить ядра");
    out("  --memory <МБ>          256|512|768|1024|1536|2048|4096|8192");
    out("  --resolution <ШxВ>     например 1280x720");
    out("  --dpi <N>              например 240");
    out("  --no-restart           не перезапускать эмулятор (настройки применятся позже)");
    out("  --no-game              не запускать Standoff 2");
    out("  --no-gpu               не трогать GPU-предпочтение Windows");
    out("  --no-priority          не менять приоритет процессов");
    out("  --power                включить схему питания «Высокая производительность»");
    out("  --apk <файл.apk>       установить APK перед запуском игры");
    out("  --timeout <сек>        ожидание запуска эмулятора (по умолчанию 120)");
}

void print_profiles() {
    out("Профили (cpu / memory / resolution):");
    out("  auto      — по железу: до 4 ядер, 1.5–4 ГБ, 720p на слабых ПК");
    out("  fps       — максимум FPS: 4 ядра, до 4 ГБ, 1280x720@240");
    out("  balanced  — 2 ядра, 2048 МБ, 1280x720@240");
    out("  quality   — 4 ядра, до 4 ГБ, 1920x1080@320");
    out("  weak      — слабый ПК: 2 ядра, 1024 МБ, 1280x720@240");
    Profile p = auto_profile(host_logical_cores(), host_ram_mb());
    out("Ваше железо: " + std::to_string(host_logical_cores()) + " логических ядер, " +
        std::to_string(host_ram_mb() / 1024) + " ГБ ОЗУ");
    out("Автоподбор для вашего ПК: cpu=" + std::to_string(p.cpu) + " memory=" +
        std::to_string(p.memory_mb) + (p.width ? " resolution=" + std::to_string(p.width) + "x" +
                                                    std::to_string(p.height) + " dpi=" + std::to_string(p.dpi)
                                              : " resolution=не менять"));
}

int cmd_detect(const std::vector<std::wstring>& args) {
    std::wstring lc = find_ldconsole();
    for (size_t i = 0; i < args.size(); ++i) {
        if (args[i] == L"--ldconsole" && i + 1 < args.size()) lc = args[i + 1];
    }
    if (lc.empty()) {
        out("ldconsole.exe не найден. Укажите --ldconsole <путь>.");
        return 2;
    }
    out("ldconsole: " + wide_to_utf8(lc));
    const std::wstring adb = find_adb(lc);
    out("adb: " + (adb.empty() ? std::string("не найден") : wide_to_utf8(adb)));
    out("Железо: " + std::to_string(host_logical_cores()) + " ядер, " +
        std::to_string(host_ram_mb() / 1024) + " ГБ ОЗУ");
    bool ok = false;
    std::string raw;
    auto insts = list_instances(lc, &ok, &raw);
    if (!ok) {
        out("ОШИБКА: ldconsole list2 не выполнился.");
        return 2;
    }
    if (insts.empty()) {
        out("Экземпляры не найдены. Сырой вывод list2:");
        out(raw);
        return 3;
    }
    out("Экземпляры:");
    for (const auto& in : insts) {
        char buf[512];
        std::snprintf(buf, sizeof(buf), "  #%d %s | %dx%d dpi %d | %s | pid %lu | vm %lu", in.index,
                      in.title.c_str(), in.width, in.height, in.dpi, in.running ? "запущен" : "остановлен",
                      in.pid, in.vbox_pid);
        out(buf);
    }
    return 0;
}

bool next_arg(const std::vector<std::wstring>& a, size_t& i, std::wstring& out_v) {
    if (i + 1 >= a.size()) return false;
    out_v = a[++i];
    return true;
}

int cmd_boost(const std::vector<std::wstring>& args) {
    BoostOptions o;
    o.ldconsole = find_ldconsole();
    o.restart = true;
    o.start_game = true;
    o.gpu_pref = true;
    o.high_priority = true;
    const unsigned cores = host_logical_cores();
    const unsigned long long ram = host_ram_mb();
    std::wstring profile_name = L"auto";

    // Переопределения полей профиля (0 = не задано).
    int cpu_ov = 0, mem_ov = 0, w_ov = 0, h_ov = 0, dpi_ov = 0;

    auto parse_res = [](const std::wstring& v, int& w, int& h) {
        std::string s = wide_to_utf8(v);
        for (char& c : s)
            if (c == 'x' || c == 'X' || c == '*') c = ',';
        const size_t c = s.find(',');
        long long a = 0, b = 0;
        if (c != std::string::npos && so2::parse_int(s.substr(0, c), a) && so2::parse_int(s.substr(c + 1), b)) {
            w = static_cast<int>(a);
            h = static_cast<int>(b);
        }
    };

    for (size_t i = 0; i < args.size(); ++i) {
        const std::wstring& a = args[i];
        std::wstring v;
        long long n = 0;
        if (a == L"--ldconsole") {
            if (next_arg(args, i, v)) o.ldconsole = v;
        } else if (a == L"--index") {
            if (next_arg(args, i, v) && so2::parse_int(wide_to_utf8(v), n)) o.index = static_cast<int>(n);
        } else if (a == L"--profile") {
            if (next_arg(args, i, v)) profile_name = v;
        } else if (a == L"--cpu") {
            if (next_arg(args, i, v) && so2::parse_int(wide_to_utf8(v), n)) cpu_ov = static_cast<int>(n);
        } else if (a == L"--memory") {
            if (next_arg(args, i, v) && so2::parse_int(wide_to_utf8(v), n)) mem_ov = static_cast<int>(n);
        } else if (a == L"--resolution") {
            if (next_arg(args, i, v)) parse_res(v, w_ov, h_ov);
        } else if (a == L"--dpi") {
            if (next_arg(args, i, v) && so2::parse_int(wide_to_utf8(v), n)) dpi_ov = static_cast<int>(n);
        } else if (a == L"--no-restart") {
            o.restart = false;
        } else if (a == L"--no-game") {
            o.start_game = false;
        } else if (a == L"--no-gpu") {
            o.gpu_pref = false;
        } else if (a == L"--no-priority") {
            o.high_priority = false;
        } else if (a == L"--power") {
            o.power_plan = true;
        } else if (a == L"--apk") {
            if (next_arg(args, i, v)) o.apk = v;
        } else if (a == L"--timeout") {
            if (next_arg(args, i, v) && so2::parse_int(wide_to_utf8(v), n)) o.start_timeout_sec = static_cast<int>(n);
        }
    }

    Profile named;
    if (!named_profile(wide_to_utf8(profile_name), cores, ram, named)) {
        out("Неизвестный профиль: " + wide_to_utf8(profile_name) + " (auto|fps|balanced|quality|weak)");
        return 2;
    }
    o.profile = named;
    if (cpu_ov != 0) {
        if (!valid_cpu(cpu_ov)) {
            out("CPU: допустимо 1-4 ядра.");
            return 2;
        }
        o.profile.cpu = cpu_ov;
    }
    if (mem_ov != 0) {
        if (!valid_memory(mem_ov)) {
            out("Память: допустимо 256/512/768/1024/1536/2048/4096/8192 МБ.");
            return 2;
        }
        o.profile.memory_mb = mem_ov;
    }
    if (w_ov > 0 && h_ov > 0) {
        o.profile.width = w_ov;
        o.profile.height = h_ov;
        if (dpi_ov > 0) o.profile.dpi = dpi_ov;
        else if (o.profile.dpi <= 0) o.profile.dpi = 240;
    } else if (dpi_ov > 0 && o.profile.width > 0) {
        o.profile.dpi = dpi_ov;
    }
    int w = o.profile.width, h = o.profile.height, dpi = o.profile.dpi;
    if (w > 0 && !normalize_resolution(w, h, dpi)) {
        out("Некорректное разрешение/DPI (например 1280x720, DPI 240).");
        return 2;
    }
    o.profile.width = w;
    o.profile.height = h;
    o.profile.dpi = dpi;
    if (!o.profile.name.empty() && (cpu_ov || mem_ov || w_ov)) o.profile.name = o.profile.name + "+custom";

    auto logger = [](const std::string& s) { out(s); };
    if (o.ldconsole.empty()) {
        out("ОШИБКА: ldconsole.exe не найден. Укажите --ldconsole <путь>.");
        return 2;
    }
    const bool result = apply_boost(o, logger);
    return result ? 0 : 1;
}

}  // namespace

int run_cli(int argc, wchar_t** argv) {
    // argv[0] = exe, argv[1] = команда (флаг --cli уже удалён в main.cpp)
    std::vector<std::wstring> args;
    for (int i = 1; i < argc; ++i) args.push_back(argv[i]);
    if (args.empty()) {
        print_usage();
        return 0;
    }
    const std::wstring cmd = args[0];
    std::vector<std::wstring> rest(args.begin() + 1, args.end());
    for (const auto& a : rest) {
        if (a == L"--help" || a == L"-h" || a == L"/?") {
            print_usage();
            return 0;
        }
    }
    if (cmd == L"detect") return cmd_detect(rest);
    if (cmd == L"profiles") {
        print_profiles();
        return 0;
    }
    if (cmd == L"boost") return cmd_boost(rest);
    if (cmd == L"help" || cmd == L"--help" || cmd == L"-h") {
        print_usage();
        return 0;
    }
    out("Неизвестная команда: " + wide_to_utf8(cmd));
    print_usage();
    return 2;
}

}  // namespace so2
