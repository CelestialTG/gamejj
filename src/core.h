// core.h — портируемое ядро SO2Boost (без Windows API): парсинг вывода
// ldconsole list2, работа с INI-файлами, профили производительности.
// Компилируется и тестируется обычным g++/clang (см. tests/test_core.cpp).
#pragma once

#include <algorithm>
#include <cctype>
#include <cstdint>
#include <sstream>
#include <string>
#include <utility>
#include <vector>

namespace so2 {

// ---------------------------------------------------------------- строки ---

inline std::string trim(const std::string& s) {
    size_t a = 0, b = s.size();
    while (a < b && static_cast<unsigned char>(s[a]) <= ' ') ++a;
    while (b > a && static_cast<unsigned char>(s[b - 1]) <= ' ') --b;
    return s.substr(a, b - a);
}

inline std::string to_lower(std::string s) {
    for (char& c : s) c = static_cast<char>(std::tolower(static_cast<unsigned char>(c)));
    return s;
}

inline std::vector<std::string> split(const std::string& s, char sep) {
    std::vector<std::string> out;
    std::string cur;
    for (char c : s) {
        if (c == sep) {
            out.push_back(cur);
            cur.clear();
        } else {
            cur.push_back(c);
        }
    }
    out.push_back(cur);
    return out;
}

// Строгий парсер неотрицательных/отрицательных целых. Возвращает false,
// если в строке есть что-то кроме числа (пробелы по краям допускаются).
inline bool parse_int(const std::string& s, long long& out) {
    std::string t = trim(s);
    if (t.empty()) return false;
    size_t i = 0;
    bool neg = false;
    if (t[0] == '-') {
        neg = true;
        i = 1;
    } else if (t[0] == '+') {
        i = 1;
    }
    if (i >= t.size()) return false;
    long long v = 0;
    for (; i < t.size(); ++i) {
        if (!std::isdigit(static_cast<unsigned char>(t[i]))) return false;
        v = v * 10 + (t[i] - '0');
        if (v > 4000000000LL) return false;
    }
    out = neg ? -v : v;
    return true;
}

// ------------------------------------------------------------ экземпляры ---

// Одна строка вывода `ldconsole.exe list2`:
// index,title,top_hwnd,bound_hwnd,running,pid,vbox_pid,width,height,dpi
// Поле title может содержать запятые — поэтому 8 последних полей разбираются
// с конца строки.
struct Instance {
    int index = -1;
    std::string title;  // UTF-8
    long long top_hwnd = 0;
    long long bound_hwnd = 0;
    bool running = false;
    unsigned long pid = 0;       // процесс фронтенда (dnplayer.exe)
    unsigned long vbox_pid = 0;  // процесс виртуальной машины (*BoxHeadless.exe)
    int width = 0;
    int height = 0;
    int dpi = 0;
};

inline bool parse_list2_line(const std::string& raw, Instance& out) {
    const std::string line = trim(raw);
    if (line.empty()) return false;

    std::vector<std::string> t = split(line, ',');
    const size_t tail = 8;  // top_hwnd..dpi
    if (t.size() < 2 + tail) return false;

    const size_t title_end = t.size() - tail;  // исключительно
    Instance r;
    long long v = 0;
    if (!parse_int(t[0], v) || v < 0 || v > 1000000) return false;
    r.index = static_cast<int>(v);

    // title = t[1] (+ t[2..title_end-1], если в имени были запятые)
    std::string title = t[1];
    for (size_t i = 2; i < title_end; ++i) title += "," + t[i];
    r.title = trim(title);

    const std::string* f = &t[title_end];
    long long a = 0, b = 0, c = 0, d = 0, e = 0, g = 0, h = 0, k = 0;
    if (!parse_int(f[0], a) || !parse_int(f[1], b) || !parse_int(f[2], c) ||
        !parse_int(f[3], d) || !parse_int(f[4], e) || !parse_int(f[5], g) ||
        !parse_int(f[6], h) || !parse_int(f[7], k)) {
        return false;
    }
    r.top_hwnd = a;
    r.bound_hwnd = b;
    r.running = (c != 0);
    r.pid = static_cast<unsigned long>(d);
    r.vbox_pid = static_cast<unsigned long>(e);
    r.width = static_cast<int>(g);
    r.height = static_cast<int>(h);
    r.dpi = static_cast<int>(k);
    out = r;
    return true;
}

inline std::vector<Instance> parse_list2(const std::string& text) {
    std::vector<Instance> out;
    std::istringstream in(text);
    std::string line;
    while (std::getline(in, line)) {
        Instance inst;
        if (parse_list2_line(line, inst)) out.push_back(inst);
    }
    return out;
}

// ------------------------------------------------------------------ INI ---

// Простой INI без секций: строки "key=value", комментарии "#" / ";".
// Порядок строк сохраняется, чтобы файл можно было аккуратно переписать.
struct IniFile {
    std::vector<std::pair<std::string, std::string>> items;  // key=="" — комментарий/пустая строка

    static IniFile parse(const std::string& text) {
        IniFile f;
        std::istringstream in(text);
        std::string line;
        while (std::getline(in, line)) {
            if (!line.empty() && line.back() == '\r') line.pop_back();
            const std::string t = trim(line);
            if (t.empty() || t[0] == '#' || t[0] == ';') {
                f.items.emplace_back(std::string(), line);
                continue;
            }
            const size_t eq = t.find('=');
            if (eq == std::string::npos) {
                f.items.emplace_back(std::string(), line);
                continue;
            }
            const std::string k = trim(t.substr(0, eq));
            const std::string v = trim(t.substr(eq + 1));
            if (k.empty()) {
                f.items.emplace_back(std::string(), line);
            } else {
                f.items.emplace_back(k, v);
            }
        }
        return f;
    }

    std::string get(const std::string& key, const std::string& def = std::string()) const {
        for (const auto& kv : items) {
            if (kv.first == key) return kv.second;
        }
        return def;
    }

    bool has(const std::string& key) const {
        for (const auto& kv : items) {
            if (kv.first == key) return true;
        }
        return false;
    }

    void set(const std::string& key, const std::string& value) {
        for (auto& kv : items) {
            if (kv.first == key) {
                kv.second = value;
                return;
            }
        }
        items.emplace_back(key, value);
    }

    void remove(const std::string& key) {
        items.erase(std::remove_if(items.begin(), items.end(),
                                   [&](const std::pair<std::string, std::string>& kv) {
                                       return kv.first == key;
                                   }),
                    items.end());
    }

    std::string dump() const {
        std::string out;
        for (const auto& kv : items) {
            if (kv.first.empty()) {
                out += kv.second;
            } else {
                out += kv.first;
                out += '=';
                out += kv.second;
            }
            out += "\r\n";
        }
        return out;
    }
};

// --------------------------------------------------------------- профили ---

// cpu/memory/resolution == 0 означают "не менять".
struct Profile {
    std::string name;
    int cpu = 0;
    int memory_mb = 0;
    int width = 0;
    int height = 0;
    int dpi = 0;
};

inline bool valid_cpu(int c) { return c >= 1 && c <= 4; }

inline bool valid_memory(int mb) {
    switch (mb) {
        case 256:
        case 512:
        case 768:
        case 1024:
        case 1536:
        case 2048:
        case 4096:
        case 8192:
            return true;
        default:
            return false;
    }
}

// Разрешение приводится к чётным значениям в разумных пределах.
inline bool normalize_resolution(int& w, int& h, int& dpi) {
    if (w < 320 || h < 320 || w > 7680 || h > 7680) return false;
    if (dpi < 100 || dpi > 700) return false;
    w &= ~1;
    h &= ~1;
    return true;
}

inline Profile make_profile(const std::string& name, int cpu, int mem, int w, int h, int dpi) {
    Profile p;
    p.name = name;
    p.cpu = cpu;
    p.memory_mb = mem;
    p.width = w;
    p.height = h;
    p.dpi = dpi;
    return p;
}

// Автоподбор под железо: не отдаём эмулятору больше половины ядер и
// разумную долю RAM, чтобы игра не тормозила из-за самой Windows.
inline Profile auto_profile(unsigned host_cores, unsigned long long host_ram_mb) {
    if (host_cores <= 2 || host_ram_mb <= 4u * 1024u) {
        return make_profile("auto (weak)", 2, 1024, 1280, 720, 240);
    }
    Profile p;
    p.name = "auto";
    p.cpu = static_cast<int>(std::min<unsigned>(std::max<unsigned>(host_cores / 2, 2), 4));
    if (host_ram_mb >= 15000) {
        p.memory_mb = 4096;
    } else if (host_ram_mb >= 7000) {
        p.memory_mb = 2048;
    } else {
        p.memory_mb = 1536;
    }
    // На слабых машинах снижаем разрешение — это главный рычаг FPS.
    if (host_cores <= 4 || host_ram_mb < 7000) {
        p.width = 1280;
        p.height = 720;
        p.dpi = 240;
    }
    return p;
}

inline bool named_profile(const std::string& raw, unsigned host_cores,
                          unsigned long long host_ram_mb, Profile& out) {
    const std::string n = to_lower(trim(raw));
    if (n == "auto") {
        out = auto_profile(host_cores, host_ram_mb);
        return true;
    }
    if (n == "fps") {
        // Максимум FPS: 4 ядра, память по возможности, 720p.
        out = make_profile("fps", 4, host_ram_mb >= 7000 ? 4096 : 2048, 1280, 720, 240);
        return true;
    }
    if (n == "balanced") {
        out = make_profile("balanced", 2, 2048, 1280, 720, 240);
        return true;
    }
    if (n == "quality") {
        out = make_profile("quality", 4, host_ram_mb >= 7000 ? 4096 : 2048, 1920, 1080, 320);
        return true;
    }
    if (n == "weak") {
        out = make_profile("weak", 2, 1024, 1280, 720, 240);
        return true;
    }
    return false;
}

// Формирование аргументов для `ldconsole modify` (без имени программы).
// Возвращает пустую строку, если менять нечего.
inline std::string build_modify_args(int index, const Profile& p) {
    std::string args;
    const std::string idx = std::to_string(index);
    if (valid_cpu(p.cpu)) args += " --cpu " + std::to_string(p.cpu);
    if (valid_memory(p.memory_mb)) args += " --memory " + std::to_string(p.memory_mb);
    int w = p.width, h = p.height, dpi = p.dpi;
    if (w > 0 && h > 0 && dpi > 0 && normalize_resolution(w, h, dpi)) {
        args += " --resolution " + std::to_string(w) + "," +
                std::to_string(h) + "," + std::to_string(dpi);
    }
    if (args.empty()) return args;
    return "--index " + idx + args;
}

}  // namespace so2
