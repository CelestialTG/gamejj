// ldplayer.cpp — обёртка над ldconsole.exe и adb.exe.
#include "ldplayer.h"

#include <algorithm>
#include <set>

namespace so2 {

static const wchar_t* kGpuPrefsKey = L"Software\\Microsoft\\DirectX\\UserGpuPreferences";

std::wstring find_ldconsole() {
    // 1) явная переменная окружения
    wchar_t env[MAX_PATH * 2];
    DWORD n = GetEnvironmentVariableW(L"LDPLAYER_HOME", env, static_cast<DWORD>(std::size(env)));
    if (n > 0 && n < std::size(env)) {
        std::wstring p = std::wstring(env, n) + L"\\ldconsole.exe";
        if (file_exists(p)) return p;
    }

    // 2) быстрые стандартные места установки (без обхода диска)
    auto check = [](const std::wstring& base) -> std::wstring {
        for (const wchar_t* sub : {L"\\LDPlayer\\LDPlayer14\\ldconsole.exe",
                                   L"\\LDPlayer\\LDPlayer9\\ldconsole.exe",
                                   L"\\LDPlayer\\LDPlayer64\\ldconsole.exe",
                                   L"\\LDPlayer14\\ldconsole.exe",
                                   L"\\LDPlayer9\\ldconsole.exe",
                                   L"\\LDPlayer\\ldconsole.exe",
                                   L"\\leidian\\LDPlayer14\\ldconsole.exe",
                                   L"\\leidian\\LDPlayer9\\ldconsole.exe",
                                   L"\\leidian\\ldconsole.exe"}) {
            const std::wstring p = base + sub;
            if (file_exists(p)) return p;
        }
        return std::wstring();
    };
    const wchar_t* fixed_bases[] = {L"C:", L"D:", L"E:", L"F:", L"G:", L"H:"};
    for (const wchar_t* d : fixed_bases) {
        const std::wstring p = check(d);
        if (!p.empty()) return p;
    }
    for (const wchar_t* env_name : {L"ProgramFiles", L"ProgramFiles(x86)", L"LOCALAPPDATA", L"ProgramData"}) {
        wchar_t base[MAX_PATH * 2];
        const DWORD m = GetEnvironmentVariableW(env_name, base, static_cast<DWORD>(std::size(base)));
        if (m == 0 || m >= std::size(base)) continue;
        const std::wstring p = check(base);
        if (!p.empty()) return p;
    }

    // 3) быстрый обход дисков (глубина 3) — на случай нестандартной установки
    for (const wchar_t* d : fixed_bases) {
        if (!dir_exists(d)) continue;
        std::vector<std::wstring> exes = list_exe_files(d, 3);
        for (const auto& e : exes) {
            std::wstring lower = e;
            std::transform(lower.begin(), lower.end(), lower.begin(), towlower);
            if (lower.size() >= 14 && lower.compare(lower.size() - 14, 14, L"\\ldconsole.exe") == 0) {
                return e;
            }
        }
    }
    return std::wstring();
}

std::wstring emulator_root(const std::wstring& ldconsole) {
    const size_t pos = ldconsole.find_last_of(L"\\/");
    return pos == std::wstring::npos ? std::wstring() : ldconsole.substr(0, pos);
}

std::vector<Instance> list_instances(const std::wstring& ldconsole, bool* ok, std::string* raw_out) {
    std::vector<Instance> result;
    if (ok) *ok = false;
    if (ldconsole.empty()) return result;
    std::string out;
    DWORD code = 0;
    bool timed_out = false;
    const bool ran = run_capture(quote_arg(ldconsole) + L" list2", out, code, 15000, &timed_out);
    if (raw_out) *raw_out = out;
    if (!ran || timed_out) return result;
    result = parse_list2(out);
    if (ok) *ok = true;
    return result;
}

bool instance_running(const std::wstring& ldconsole, int index) {
    std::string out;
    DWORD code = 0;
    if (!run_capture(quote_arg(ldconsole) + L" isrunning --index " + std::to_wstring(index), out, code, 8000)) {
        return false;
    }
    return trim(out) == "1" || trim(out) == "running";
}

bool launch_instance(const std::wstring& ldconsole, int index, std::string* log) {
    std::string out;
    DWORD code = 0;
    bool timed_out = false;
    const bool ran = run_capture(quote_arg(ldconsole) + L" launch --index " + std::to_wstring(index),
                                 out, code, 60000, &timed_out);
    if (log) *log = out;
    return ran && !timed_out;
}

bool quit_instance(const std::wstring& ldconsole, int index, std::string* log) {
    std::string out;
    DWORD code = 0;
    bool timed_out = false;
    const bool ran = run_capture(quote_arg(ldconsole) + L" quit --index " + std::to_wstring(index),
                                 out, code, 30000, &timed_out);
    if (log) *log = out;
    return ran && !timed_out;
}

bool run_app(const std::wstring& ldconsole, int index, const std::wstring& package, std::string* log) {
    std::string out;
    DWORD code = 0;
    bool timed_out = false;
    const bool ran = run_capture(quote_arg(ldconsole) + L" runapp --index " + std::to_wstring(index) +
                                     L" --packagename " + package,
                                 out, code, 30000, &timed_out);
    if (log) *log = out;
    return ran && !timed_out;
}

bool install_app(const std::wstring& ldconsole, int index, const std::wstring& apk_path, std::string* log) {
    std::string out;
    DWORD code = 0;
    bool timed_out = false;
    const bool ran = run_capture(quote_arg(ldconsole) + L" installapp --index " + std::to_wstring(index) +
                                     L" --filename " + quote_arg(apk_path),
                                 out, code, 30 * 60 * 1000, &timed_out);
    if (log) *log = out;
    return ran && !timed_out;
}

bool modify_instance(const std::wstring& ldconsole, int index, const Profile& profile, std::string* log) {
    std::string out;
    DWORD code = 0;
    bool timed_out = false;
    const std::string args = build_modify_args(index, profile);
    if (args.empty()) {
        if (log) log->clear();
        return true;
    }
    const std::wstring cmd = quote_arg(ldconsole) + L" modify " + utf8_to_wide(args);
    const bool ran = run_capture(cmd, out, code, 20000, &timed_out);
    if (log) *log = out;
    return ran && !timed_out;
}

std::wstring find_adb(const std::wstring& ldconsole) {
    if (ldconsole.empty()) return std::wstring();
    const std::wstring root = emulator_root(ldconsole);
    for (const wchar_t* rel : {L"\\adb.exe", L"\\..\\adb.exe", L"\\platform-tools\\adb.exe"}) {
        const std::wstring p = root + rel;
        if (file_exists(p)) return p;
    }
    wchar_t found[MAX_PATH * 2];
    if (SearchPathW(nullptr, L"adb.exe", nullptr, static_cast<DWORD>(std::size(found)), found, nullptr) > 0) {
        return std::wstring(found);
    }
    return std::wstring();
}

std::vector<int> adb_ports_for(int index) {
    // Официальная документация LDPlayer: 5555 + index*2;
    // часть версий слушает 5554 + index*2 — проверяем оба варианта.
    return {5555 + index * 2, 5554 + index * 2};
}

int package_installed(const std::wstring& adb_exe, int index, const std::wstring& package) {
    if (adb_exe.empty()) return -1;
    const std::string pkg = wide_to_utf8(package);
    const std::wstring adb = quote_arg(adb_exe);
    for (int port : adb_ports_for(index)) {
        const std::wstring dev = L"127.0.0.1:" + std::to_wstring(port);
        std::string out;
        DWORD code = 0;
        // Подключаемся (если уже подключён — не страшно), затем pm list packages.
        run_capture(adb + L" connect " + dev, out, code, 8000);
        out.clear();
        code = 0;
        const bool ran = run_capture(adb + L" -s " + dev + L" shell pm list packages " + package,
                                     out, code, 12000);
        const std::string lower = to_lower(out);
        if (lower.find("package:" + pkg) != std::string::npos) return 1;
        // Устройство недоступно на этом порту — пробуем следующий.
        if (!ran || lower.find("error") != std::string::npos || lower.find("not found") != std::string::npos ||
            lower.find("offline") != std::string::npos || lower.find("cannot") != std::string::npos ||
            lower.find("unable") != std::string::npos) {
            continue;
        }
        // Команда выполнилась без ошибок, но пакета в списке нет.
        if (code == 0) return 0;
    }
    return -1;
}

int set_high_performance_gpu(const std::vector<std::wstring>& exe_paths) {
    int changed = 0;
    std::set<std::wstring> seen;
    for (const auto& raw : exe_paths) {
        const std::wstring path = raw;
        if (path.empty()) continue;
        std::wstring lower = path;
        std::transform(lower.begin(), lower.end(), lower.begin(), towlower);
        if (!seen.insert(lower).second) continue;

        std::wstring existing;
        std::wstring value = L"GpuPreference=2;";
        if (reg_get_string(HKEY_CURRENT_USER, kGpuPrefsKey, path, existing)) {
            if (existing.find(L"GpuPreference=2;") != std::wstring::npos) continue;
            // Сохраняем прочие поля (AutoHDREnable и т.п.), меняем только GpuPreference.
            value = existing;
            const size_t pos = value.find(L"GpuPreference=");
            if (pos != std::wstring::npos) {
                const size_t semi = value.find(L';', pos);
                if (semi != std::wstring::npos) {
                    value.replace(pos, semi - pos + 1, L"GpuPreference=2;");
                } else {
                    value += L"GpuPreference=2;";
                }
            } else {
                value += L"GpuPreference=2;";
            }
        }
        if (reg_set_string(HKEY_CURRENT_USER, kGpuPrefsKey, path, value)) ++changed;
    }
    return changed;
}

std::vector<std::wstring> emulator_gpu_candidates(const std::wstring& ldconsole,
                                                  const std::vector<Instance>& insts) {
    std::vector<std::wstring> out;
    // 1) реальные пути процессов запущенных экземпляров (самый надёжный источник)
    for (const auto& in : insts) {
        if (!in.running) continue;
        for (DWORD pid : {in.pid, in.vbox_pid}) {
            if (pid == 0) continue;
            std::wstring p;
            if (process_image_path(pid, p)) out.push_back(p);
        }
    }
    if (ldconsole.empty()) return out;

    // 2) exe в папке LDPlayer (dnplayer и т.п.) и в соседних папках ldplayerbox
    const std::wstring root = emulator_root(ldconsole);
    const std::wstring parent = root + L"\\..";
    for (const auto& dir : {root, parent}) {
        std::vector<std::wstring> dirs;
        dirs.push_back(dir);
        // все подпапки первого уровня с "box" в имени (ldplayerbox, LdBoxSVC и т.п.)
        WIN32_FIND_DATAW fd;
        HANDLE h = FindFirstFileW((dir + L"\\*").c_str(), &fd);
        if (h != INVALID_HANDLE_VALUE) {
            do {
                if ((fd.dwFileAttributes & FILE_ATTRIBUTE_DIRECTORY) && fd.cFileName[0] != L'.') {
                    std::wstring nm = fd.cFileName;
                    std::transform(nm.begin(), nm.end(), nm.begin(), towlower);
                    if (nm.find(L"box") != std::wstring::npos || nm.find(L"ldplayer") != std::wstring::npos) {
                        dirs.push_back(dir + L"\\" + fd.cFileName);
                    }
                }
            } while (FindNextFileW(h, &fd));
            FindClose(h);
        }
        for (const auto& d : dirs) {
            for (const auto& e : list_exe_files(d, 0)) {
                std::wstring lower = e;
                std::transform(lower.begin(), lower.end(), lower.begin(), towlower);
                const size_t slash = lower.find_last_of(L"\\/");
                const std::wstring base = slash == std::wstring::npos ? lower : lower.substr(slash + 1);
                if (base.find(L"dnplayer") != std::wstring::npos || base.find(L"boxheadless") != std::wstring::npos ||
                    base.find(L"boxsvc") != std::wstring::npos || base.find(L"ldvbox") != std::wstring::npos ||
                    base.find(L"dnmultiplayer") != std::wstring::npos || base.find(L"ldplayer") != std::wstring::npos ||
                    base.find(L"ldmultiplayer") != std::wstring::npos) {
                    out.push_back(e);
                }
            }
        }
    }
    return out;
}

}  // namespace so2
