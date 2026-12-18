// gui.cpp — GUI на Win32 API. Без MFC/Qt: собирается в один exe (~1 МБ).
//
// Управление:
//  - при старте ищем ldconsole.exe (кнопка «Найти» / поле пути);
//  - выбираем экземпляр из выпадающего списка;
//  - выбираем профиль (auto/fps/balanced/quality/weak или ручные значения);
//  - «Буст + запуск Standoff 2»: применяет настройки, перезапускает
//    эмулятор, выставляет GPU-предпочтение, приоритеты и запускает игру;
//  - лог показывает каждый шаг.
#include "gui.h"

#include <commctrl.h>
#include <commdlg.h>
#include <shellapi.h>

#include <algorithm>
#include <cwchar>
#include <cstdio>
#include <sstream>
#include <vector>

#include "resource.h"
#include "util_win.h"

namespace so2 {
namespace {

// --- ID элементов ----------------------------------------------------------
enum : int {
    IDC_LDCONSOLE = 1001,
    IDC_BROWSE,
    IDC_AUTODETECT,
    IDC_INSTANCES,
    IDC_REFRESH,
    IDC_PROFILE,
    IDC_CPU,
    IDC_MEM,
    IDC_RES,
    IDC_DPI,
    IDC_CHK_RESTART,
    IDC_CHK_GAME,
    IDC_CHK_GPU,
    IDC_CHK_PRIO,
    IDC_CHK_POWER,
    IDC_APK,
    IDC_APK_BROWSE,
    IDC_BTN_BOOST,
    IDC_BTN_APPLY,
    IDC_BTN_LAUNCH_GAME,
    IDC_BTN_OPEN_FOLDER,
    IDC_LOG,
    IDC_STATUS
};

const wchar_t* kClassName = L"SO2BoostWindowClass";

struct AppState {
    HWND hwnd = nullptr;
    HWND edit_ld = nullptr;
    HWND combo_inst = nullptr;
    HWND combo_profile = nullptr;
    HWND edit_cpu = nullptr;
    HWND edit_mem = nullptr;
    HWND edit_res = nullptr;
    HWND edit_dpi = nullptr;
    HWND chk_restart = nullptr;
    HWND chk_game = nullptr;
    HWND chk_gpu = nullptr;
    HWND chk_prio = nullptr;
    HWND chk_power = nullptr;
    HWND edit_apk = nullptr;
    HWND btn_boost = nullptr;
    HWND btn_apply = nullptr;
    HWND btn_launch_game = nullptr;
    HWND btn_open_folder = nullptr;
    HWND edit_log = nullptr;
    HWND status = nullptr;

    std::vector<Instance> instances;
    std::wstring config_path;
    std::wstring ldconsole;
    bool busy = false;
    HFONT font = nullptr;
    HFONT font_mono = nullptr;

    // Сохранённые настройки
    std::wstring cfg_index = L"0";
    std::wstring cfg_profile = L"auto";
    std::wstring cfg_cpu = L"0";
    std::wstring cfg_mem = L"0";
    std::wstring cfg_res = L"0";
    std::wstring cfg_dpi = L"0";
    std::wstring cfg_restart = L"1";
    std::wstring cfg_game = L"1";
    std::wstring cfg_gpu = L"1";
    std::wstring cfg_prio = L"1";
    std::wstring cfg_power = L"0";
    std::wstring cfg_apk;
};

AppState g_app;

// ------------------------------------------------------------------ утилиты

std::wstring hwnd_text(HWND h) {
    const int n = GetWindowTextLengthW(h);
    std::wstring s(static_cast<size_t>(n) + 1, L'\0');
    GetWindowTextW(h, &s[0], n + 1);
    s.resize(static_cast<size_t>(n));
    return s;
}

void set_text(HWND h, const std::wstring& s) { SetWindowTextW(h, s.c_str()); }

void log_line(const std::string& utf8) {
    if (!g_app.edit_log) return;
    std::wstring w = utf8_to_wide(utf8) + L"\r\n";
    const int len = GetWindowTextLengthW(g_app.edit_log);
    SendMessageW(g_app.edit_log, EM_SETSEL, len, len);
    SendMessageW(g_app.edit_log, EM_REPLACESEL, FALSE, reinterpret_cast<LPARAM>(w.c_str()));
    SendMessageW(g_app.edit_log, EM_SCROLLCARET, 0, 0);
}

void set_status(const std::wstring& s) {
    if (g_app.status) set_text(g_app.status, s);
}

void enable_controls(bool en, bool include_readonly = true) {
    g_app.busy = !en;
    for (HWND h : {g_app.edit_ld, g_app.combo_inst, g_app.combo_profile, g_app.edit_cpu, g_app.edit_mem,
                   g_app.edit_res, g_app.edit_dpi, g_app.chk_restart, g_app.chk_game, g_app.chk_gpu,
                   g_app.chk_prio, g_app.chk_power, g_app.edit_apk, g_app.btn_boost, g_app.btn_apply,
                   g_app.btn_launch_game, g_app.btn_open_folder}) {
        if (h) EnableWindow(h, en ? TRUE : FALSE);
    }
    if (!include_readonly) return;
    MSG msg;
    while (PeekMessageW(&msg, nullptr, 0, 0, PM_REMOVE)) {
        TranslateMessage(&msg);
        DispatchMessageW(&msg);
    }
}

bool chk(HWND h) { return SendMessageW(h, BM_GETCHECK, 0, 0) == BST_CHECKED; }
void set_check(HWND h, const std::wstring& v) {
    SendMessageW(h, BM_SETCHECK, (v == L"1" || v == L"true") ? BST_CHECKED : BST_UNCHECKED, 0);
}

int combo_cur(HWND h) { return static_cast<int>(SendMessageW(h, CB_GETCURSEL, 0, 0)); }
void combo_sel(HWND h, int idx) { SendMessageW(h, CB_SETCURSEL, idx, 0); }

std::string w2a(const std::wstring& s) { return wide_to_utf8(s); }
std::wstring a2w(const std::string& s) { return utf8_to_wide(s); }

// ------------------------------------------------------------------ конфиг

// Портативный конфиг: so2boost.ini рядом с exe.
void load_config() {
    g_app.config_path = exe_dir_wide() + L"\\so2boost.ini";
    std::string data;
    IniFile ini;
    if (read_file(g_app.config_path, data)) {
        std::string s = data;
        if (s.size() >= 3 && static_cast<unsigned char>(s[0]) == 0xEF &&
            static_cast<unsigned char>(s[1]) == 0xBB && static_cast<unsigned char>(s[2]) == 0xBF) {
            s.erase(0, 3);
        }
        ini = IniFile::parse(s);
    }
    const std::string ld = ini.get("ldconsole");
    g_app.ldconsole = a2w(ld);
    if (ini.has("index")) g_app.cfg_index = a2w(ini.get("index"));
    if (ini.has("profile")) g_app.cfg_profile = a2w(ini.get("profile"));
    if (ini.has("cpu")) g_app.cfg_cpu = a2w(ini.get("cpu"));
    if (ini.has("memory")) g_app.cfg_mem = a2w(ini.get("memory"));
    if (ini.has("resolution")) g_app.cfg_res = a2w(ini.get("resolution"));
    if (ini.has("dpi")) g_app.cfg_dpi = a2w(ini.get("dpi"));
    if (ini.has("restart")) g_app.cfg_restart = a2w(ini.get("restart"));
    if (ini.has("start_game")) g_app.cfg_game = a2w(ini.get("start_game"));
    if (ini.has("gpu_pref")) g_app.cfg_gpu = a2w(ini.get("gpu_pref"));
    if (ini.has("high_priority")) g_app.cfg_prio = a2w(ini.get("high_priority"));
    if (ini.has("power_plan")) g_app.cfg_power = a2w(ini.get("power_plan"));
    if (ini.has("apk")) g_app.cfg_apk = a2w(ini.get("apk"));
}

void save_config() {
    std::string data;
    IniFile ini;
    if (read_file(g_app.config_path, data)) {
        std::string s = data;
        if (s.size() >= 3 && static_cast<unsigned char>(s[0]) == 0xEF &&
            static_cast<unsigned char>(s[1]) == 0xBB && static_cast<unsigned char>(s[2]) == 0xBF) {
            s.erase(0, 3);
        }
        ini = IniFile::parse(s);
    }
    ini.set("ldconsole", w2a(g_app.ldconsole));
    int cur_index = 0;
    {
        const int ci = combo_cur(g_app.combo_inst);
        if (ci >= 0 && static_cast<size_t>(ci) < g_app.instances.size()) {
            cur_index = g_app.instances[static_cast<size_t>(ci)].index;
        }
    }
    ini.set("index", std::to_string(cur_index));
    ini.set("profile", w2a(hwnd_text(g_app.combo_profile)));
    ini.set("cpu", w2a(hwnd_text(g_app.edit_cpu)));
    ini.set("memory", w2a(hwnd_text(g_app.edit_mem)));
    ini.set("resolution", w2a(hwnd_text(g_app.edit_res)));
    ini.set("dpi", w2a(hwnd_text(g_app.edit_dpi)));
    ini.set("restart", chk(g_app.chk_restart) ? "1" : "0");
    ini.set("start_game", chk(g_app.chk_game) ? "1" : "0");
    ini.set("gpu_pref", chk(g_app.chk_gpu) ? "1" : "0");
    ini.set("high_priority", chk(g_app.chk_prio) ? "1" : "0");
    ini.set("power_plan", chk(g_app.chk_power) ? "1" : "0");
    ini.set("apk", w2a(hwnd_text(g_app.edit_apk)));
    write_file(g_app.config_path, ini.dump());
}

// Профиль из полей формы. Возвращает false, если ручные значения некорректны.
bool profile_from_form(Profile& out, std::wstring& err) {
    const std::wstring pname = hwnd_text(g_app.combo_profile);
    const std::string pn = to_lower(w2a(pname));
    const unsigned cores = host_logical_cores();
    const unsigned long long ram = host_ram_mb();
    if (!pn.empty() && pn != "custom" && pn != "ручной") {
        if (named_profile(pn, cores, ram, out)) {
            // Ручные поля имеют приоритет, если заполнены не нулями.
            long long v = 0;
            if (parse_int(w2a(hwnd_text(g_app.edit_cpu)), v) && v > 0) out.cpu = static_cast<int>(v);
            if (parse_int(w2a(hwnd_text(g_app.edit_mem)), v) && v > 0) out.memory_mb = static_cast<int>(v);
            return true;
        }
    }
    Profile p;
    p.name = "custom";
    long long v = 0;
    if (parse_int(w2a(hwnd_text(g_app.edit_cpu)), v) && v > 0) {
        if (!valid_cpu(static_cast<int>(v))) {
            err = L"CPU: допустимо 1–4 ядра";
            return false;
        }
        p.cpu = static_cast<int>(v);
    }
    if (parse_int(w2a(hwnd_text(g_app.edit_mem)), v) && v > 0) {
        if (!valid_memory(static_cast<int>(v))) {
            err = L"Память: 256/512/768/1024/1536/2048/4096/8192 МБ";
            return false;
        }
        p.memory_mb = static_cast<int>(v);
    }
    const std::wstring res = hwnd_text(g_app.edit_res);
    if (!res.empty() && res != L"0") {
        // Форматы: "1280x720" или "1280,720"
        std::wstring r = res;
        for (auto& c : r)
            if (c == L'x' || c == L'X' || c == L'*') c = L',';
        const std::string rs = w2a(r);
        const size_t comma = rs.find(',');
        long long w = 0, h = 0;
        if (comma == std::string::npos || !parse_int(rs.substr(0, comma), w) ||
            !parse_int(rs.substr(comma + 1), h) || !parse_int(w2a(hwnd_text(g_app.edit_dpi)), v)) {
            err = L"Разрешение: формат 1280x720, DPI: 240";
            return false;
        }
        int wi = static_cast<int>(w), hi = static_cast<int>(h), di = static_cast<int>(v);
        if (!normalize_resolution(wi, hi, di)) {
            err = L"Разрешение/DPI вне допустимых пределов";
            return false;
        }
        p.width = wi;
        p.height = hi;
        p.dpi = di;
    }
    out = p;
    return true;
}

// ------------------------------------------------------------- обновление

void fill_instances() {
    SendMessageW(g_app.combo_inst, CB_RESETCONTENT, 0, 0);
    g_app.instances.clear();
    if (g_app.ldconsole.empty()) return;
    bool ok = false;
    g_app.instances = list_instances(g_app.ldconsole, &ok);
    int sel = 0;
    for (size_t i = 0; i < g_app.instances.size(); ++i) {
        const Instance& in = g_app.instances[i];
        wchar_t buf[256];
        std::swprintf(buf, std::size(buf), L"#%d  %ls  [%dx%d, %ls]", in.index, in.title.c_str(), in.width,
                      in.height, in.running ? L"запущен" : L"остановлен");
        SendMessageW(g_app.combo_inst, CB_ADDSTRING, 0, reinterpret_cast<LPARAM>(buf));
        if (std::to_wstring(in.index) == g_app.cfg_index) sel = static_cast<int>(i);
    }
    if (!g_app.instances.empty()) combo_sel(g_app.combo_inst, sel);
}

void autodetect_ld(bool verbose) {
    std::wstring found = find_ldconsole();
    if (!found.empty()) {
        g_app.ldconsole = found;
        set_text(g_app.edit_ld, found);
        if (verbose) log_line("Найден: " + w2a(found));
        fill_instances();
        set_status(L"LDPlayer найден: " + found);
    } else if (verbose) {
        log_line("ldconsole.exe не найден. Укажите папку LDPlayer 14 вручную (кнопка «Обзор...»).");
        set_status(L"LDPlayer не найден");
    }
}

// ------------------------------------------------------------------- буст

BoostOptions options_from_form(Profile& prof, bool& ok) {
    ok = true;
    BoostOptions o;
    o.ldconsole = hwnd_text(g_app.edit_ld);
    const int ci = combo_cur(g_app.combo_inst);
    o.index = 0;
    if (ci >= 0 && static_cast<size_t>(ci) < g_app.instances.size()) {
        o.index = g_app.instances[static_cast<size_t>(ci)].index;
    } else {
        long long v = 0;
        if (parse_int(w2a(g_app.cfg_index), v)) o.index = static_cast<int>(v);
    }
    o.restart = chk(g_app.chk_restart);
    o.start_game = chk(g_app.chk_game);
    o.gpu_pref = chk(g_app.chk_gpu);
    o.high_priority = chk(g_app.chk_prio);
    o.power_plan = chk(g_app.chk_power);
    o.apk = hwnd_text(g_app.edit_apk);
    o.profile = prof;
    o.start_timeout_sec = 120;
    return o;
}

void do_boost(bool apply_only) {
    if (g_app.busy) return;
    Profile prof;
    std::wstring err;
    if (!profile_from_form(prof, err)) {
        MessageBoxW(g_app.hwnd, err.c_str(), L"SO2Boost", MB_ICONWARNING);
        return;
    }
    bool ok = false;
    BoostOptions o = options_from_form(prof, ok);
    if (apply_only) o.start_game = false;
    g_app.ldconsole = o.ldconsole;
    save_config();
    enable_controls(false);
    set_status(L"Выполняется...");
    log_line("==================================================");
    log_line(apply_only ? "Только применить настройки" : "Буст + запуск Standoff 2");
    const bool res = apply_boost(o, [](const std::string& s) {
        log_line(s);
        set_status(a2w(s));
    });
    enable_controls(true, false);
    set_status(res ? L"Готово" : L"Завершено с замечаниями");
    fill_instances();
}

void do_launch_game() {
    if (g_app.busy) return;
    const std::wstring lc = hwnd_text(g_app.edit_ld);
    if (lc.empty()) {
        MessageBoxW(g_app.hwnd, L"Сначала укажите ldconsole.exe", L"SO2Boost", MB_ICONWARNING);
        return;
    }
    const int ci = combo_cur(g_app.combo_inst);
    int idx = 0;
    if (ci >= 0 && static_cast<size_t>(ci) < g_app.instances.size()) idx = g_app.instances[static_cast<size_t>(ci)].index;
    enable_controls(false);
    log_line("Запускаю Standoff 2 в экземпляре #" + std::to_string(idx) + "...");
    std::string rlog;
    if (run_app(lc, idx, kStandoffPackage, &rlog)) {
        log_line("Команда запуска Standoff 2 отправлена.");
    } else {
        log_line("ОШИБКА runapp: " + trim(rlog));
    }
    enable_controls(true, false);
}

void do_browse_ld() {
    wchar_t buf[MAX_PATH * 2] = L"";
    OPENFILENAMEW ofn;
    ZeroMemory(&ofn, sizeof(ofn));
    ofn.lStructSize = sizeof(ofn);
    ofn.hwndOwner = g_app.hwnd;
    ofn.lpstrFilter = L"ldconsole.exe\0ldconsole.exe\0Программы (*.exe)\0*.exe\0Все файлы\0*.*\0";
    ofn.lpstrFile = buf;
    ofn.nMaxFile = static_cast<DWORD>(std::size(buf));
    ofn.Flags = OFN_FILEMUSTEXIST | OFN_PATHMUSTEXIST | OFN_NOCHANGEDIR;
    ofn.lpstrTitle = L"Выберите ldconsole.exe (папка LDPlayer 14)";
    if (GetOpenFileNameW(&ofn)) {
        g_app.ldconsole = buf;
        set_text(g_app.edit_ld, g_app.ldconsole);
        fill_instances();
    }
}

void do_browse_apk() {
    wchar_t buf[MAX_PATH * 2] = L"";
    OPENFILENAMEW ofn;
    ZeroMemory(&ofn, sizeof(ofn));
    ofn.lStructSize = sizeof(ofn);
    ofn.hwndOwner = g_app.hwnd;
    ofn.lpstrFilter = L"APK / XAPK (*.apk)\0*.apk\0Все файлы\0*.*\0";
    ofn.lpstrFile = buf;
    ofn.nMaxFile = static_cast<DWORD>(std::size(buf));
    ofn.Flags = OFN_FILEMUSTEXIST | OFN_PATHMUSTEXIST | OFN_NOCHANGEDIR;
    ofn.lpstrTitle = L"Выберите APK Standoff 2";
    if (GetOpenFileNameW(&ofn)) set_text(g_app.edit_apk, buf);
}

void do_open_folder() {
    const std::wstring dir = exe_dir_wide();
    if (!dir.empty()) shell_open(dir);
}

// ------------------------------------------------------------------ WndProc

LRESULT CALLBACK wnd_proc(HWND hwnd, UINT msg, WPARAM wp, LPARAM lp) {
    switch (msg) {
        case WM_CREATE:
            return 0;
        case WM_COMMAND: {
            const int id = LOWORD(wp);
            switch (id) {
                case IDC_BROWSE: do_browse_ld(); return 0;
                case IDC_AUTODETECT: autodetect_ld(true); return 0;
                case IDC_REFRESH: fill_instances(); return 0;
                case IDC_APK_BROWSE: do_browse_apk(); return 0;
                case IDC_BTN_BOOST: do_boost(false); return 0;
                case IDC_BTN_APPLY: do_boost(true); return 0;
                case IDC_BTN_LAUNCH_GAME: do_launch_game(); return 0;
                case IDC_BTN_OPEN_FOLDER: do_open_folder(); return 0;
                case IDC_PROFILE:
                    if (HIWORD(wp) == CBN_SELCHANGE) {
                        const std::wstring p = hwnd_text(g_app.combo_profile);
                        const std::string pn = to_lower(w2a(p));
                        Profile pr;
                        if (named_profile(pn, host_logical_cores(), host_ram_mb(), pr) && pr.cpu > 0) {
                            set_text(g_app.edit_cpu, std::to_wstring(pr.cpu));
                            set_text(g_app.edit_mem, std::to_wstring(pr.memory_mb));
                            if (pr.width > 0) {
                                set_text(g_app.edit_res, std::to_wstring(pr.width) + L"x" + std::to_wstring(pr.height));
                                set_text(g_app.edit_dpi, std::to_wstring(pr.dpi));
                            } else {
                                set_text(g_app.edit_res, L"0");
                                set_text(g_app.edit_dpi, L"0");
                            }
                        }
                    }
                    return 0;
                default: break;
            }
            break;
        }
        case WM_DROPFILES: {
            HDROP hd = reinterpret_cast<HDROP>(wp);
            wchar_t path[MAX_PATH * 2];
            if (DragQueryFileW(hd, 0, path, static_cast<UINT>(std::size(path)))) {
                std::wstring p = path;
                std::wstring lower = p;
                std::transform(lower.begin(), lower.end(), lower.begin(), towlower);
                if (lower.size() >= 13 && lower.compare(lower.size() - 13, 13, L"ldconsole.exe") == 0) {
                    g_app.ldconsole = p;
                    set_text(g_app.edit_ld, p);
                    fill_instances();
                } else if (lower.size() >= 4 && lower.compare(lower.size() - 4, 4, L".apk") == 0) {
                    set_text(g_app.edit_apk, p);
                }
            }
            DragFinish(hd);
            return 0;
        }
        case WM_CLOSE:
            if (g_app.busy) return 0;  // не закрываемся посреди операций с эмулятором
            save_config();
            DestroyWindow(hwnd);
            return 0;
        case WM_DESTROY:
            PostQuitMessage(0);
            return 0;
        default: break;
    }
    return DefWindowProcW(hwnd, msg, wp, lp);
}

// ------------------------------------------------------------- построение UI

HWND add_ctrl(const wchar_t* cls, const wchar_t* text, DWORD style, DWORD ex_style, int x, int y, int w,
              int h, int id, bool mono = false) {
    HWND c = CreateWindowExW(ex_style, cls, text, WS_CHILD | WS_VISIBLE | style, x, y, w, h, g_app.hwnd,
                             reinterpret_cast<HMENU>(static_cast<INT_PTR>(id)), nullptr, nullptr);
    if (c) SendMessageW(c, WM_SETFONT, reinterpret_cast<WPARAM>(mono ? g_app.font_mono : g_app.font), TRUE);
    return c;
}

void create_controls(HWND hwnd) {
    g_app.hwnd = hwnd;
    g_app.font = CreateFontW(-15, 0, 0, 0, FW_NORMAL, FALSE, FALSE, FALSE, DEFAULT_CHARSET, OUT_DEFAULT_PRECIS,
                             CLIP_DEFAULT_PRECIS, CLEARTYPE_QUALITY, DEFAULT_PITCH | FF_DONTCARE, L"Segoe UI");
    g_app.font_mono = CreateFontW(-14, 0, 0, 0, FW_NORMAL, FALSE, FALSE, FALSE, DEFAULT_CHARSET,
                                  OUT_DEFAULT_PRECIS, CLIP_DEFAULT_PRECIS, CLEARTYPE_QUALITY,
                                  FIXED_PITCH | FF_DONTCARE, L"Consolas");

    // Верхняя строка: путь к ldconsole
    add_ctrl(L"STATIC", L"Путь к ldconsole.exe (LDPlayer 14):", SS_LEFT, 0, 14, 14, 300, 18, 0);
    g_app.edit_ld = add_ctrl(L"EDIT", L"", ES_AUTOHSCROLL, WS_EX_CLIENTEDGE, 14, 36, 430, 24, IDC_LDCONSOLE);
    add_ctrl(L"BUTTON", L"Обзор...", BS_PUSHBUTTON, 0, 452, 36, 80, 24, IDC_BROWSE);
    add_ctrl(L"BUTTON", L"Найти", BS_PUSHBUTTON, 0, 540, 36, 80, 24, IDC_AUTODETECT);

    // Экземпляр
    add_ctrl(L"STATIC", L"Экземпляр эмулятора:", SS_LEFT, 0, 14, 72, 200, 18, 0);
    g_app.combo_inst = add_ctrl(L"COMBOBOX", L"", CBS_DROPDOWNLIST | WS_VSCROLL, 0, 14, 94, 380, 200, IDC_INSTANCES);
    add_ctrl(L"BUTTON", L"Обновить список", BS_PUSHBUTTON, 0, 404, 94, 110, 24, IDC_REFRESH);

    // Профиль
    add_ctrl(L"STATIC", L"Профиль производительности (главный рычаг FPS):", SS_LEFT, 0, 14, 132, 380, 18, 0);
    g_app.combo_profile = add_ctrl(L"COMBOBOX", L"", CBS_DROPDOWNLIST | WS_VSCROLL, 0, 14, 154, 220, 200, IDC_PROFILE);
    for (const wchar_t* p : {L"auto", L"fps", L"balanced", L"quality", L"weak", L"custom"}) {
        SendMessageW(g_app.combo_profile, CB_ADDSTRING, 0, reinterpret_cast<LPARAM>(p));
    }

    // Ручные поля
    add_ctrl(L"STATIC", L"CPU (1-4):", SS_LEFT, 0, 250, 158, 70, 18, 0);
    g_app.edit_cpu = add_ctrl(L"EDIT", L"0", ES_NUMBER | ES_AUTOHSCROLL, WS_EX_CLIENTEDGE, 322, 154, 48, 24, IDC_CPU);
    add_ctrl(L"STATIC", L"RAM (МБ):", SS_LEFT, 0, 380, 158, 76, 18, 0);
    g_app.edit_mem = add_ctrl(L"EDIT", L"0", ES_NUMBER | ES_AUTOHSCROLL, WS_EX_CLIENTEDGE, 456, 154, 64, 24, IDC_MEM);
    add_ctrl(L"STATIC", L"Экран (ШxВ):", SS_LEFT, 0, 14, 188, 100, 18, 0);
    g_app.edit_res = add_ctrl(L"EDIT", L"0", ES_AUTOHSCROLL, WS_EX_CLIENTEDGE, 116, 184, 96, 24, IDC_RES);
    add_ctrl(L"STATIC", L"DPI:", SS_LEFT, 0, 226, 188, 34, 18, 0);
    g_app.edit_dpi = add_ctrl(L"EDIT", L"0", ES_NUMBER | ES_AUTOHSCROLL, WS_EX_CLIENTEDGE, 262, 184, 56, 24, IDC_DPI);
    add_ctrl(L"STATIC", L"0 = не менять", SS_LEFT, 0, 330, 188, 200, 18, 0);

    // Опции
    g_app.chk_restart = add_ctrl(L"BUTTON", L"Перезапускать эмулятор (нужно для применения)", BS_AUTOCHECKBOX, 0, 14,
                                 216, 360, 20, IDC_CHK_RESTART);
    g_app.chk_game = add_ctrl(L"BUTTON", L"Запустить Standoff 2 после буста", BS_AUTOCHECKBOX, 0, 14, 238, 360, 20,
                              IDC_CHK_GAME);
    g_app.chk_gpu = add_ctrl(L"BUTTON", L"Высокопроизводительная GPU для LDPlayer (реестр Windows)", BS_AUTOCHECKBOX,
                             0, 14, 260, 360, 20, IDC_CHK_GPU);
    g_app.chk_prio = add_ctrl(L"BUTTON", L"Высокий приоритет CPU процессам эмулятора", BS_AUTOCHECKBOX, 0, 14, 282,
                              360, 20, IDC_CHK_PRIO);
    g_app.chk_power = add_ctrl(L"BUTTON", L"Схема питания «Высокая производительность»", BS_AUTOCHECKBOX, 0, 14,
                               304, 360, 20, IDC_CHK_POWER);

    // APK
    add_ctrl(L"STATIC", L"APK Standoff 2 (необязательно, если игра ещё не установлена):", SS_LEFT, 0, 14, 332,
             400, 18, 0);
    g_app.edit_apk = add_ctrl(L"EDIT", L"", ES_AUTOHSCROLL, WS_EX_CLIENTEDGE, 14, 352, 420, 24, IDC_APK);
    add_ctrl(L"BUTTON", L"Обзор...", BS_PUSHBUTTON, 0, 440, 352, 80, 24, IDC_APK_BROWSE);

    // Кнопки действий
    g_app.btn_boost = add_ctrl(L"BUTTON", L"Буст + запуск Standoff 2", BS_DEFPUSHBUTTON, 0, 14, 388, 240, 34,
                               IDC_BTN_BOOST);
    g_app.btn_apply = add_ctrl(L"BUTTON", L"Только применить настройки", BS_PUSHBUTTON, 0, 262, 388, 190, 34,
                               IDC_BTN_APPLY);
    g_app.btn_launch_game = add_ctrl(L"BUTTON", L"Запустить игру", BS_PUSHBUTTON, 0, 460, 388, 130, 34,
                                     IDC_BTN_LAUNCH_GAME);
    g_app.btn_open_folder = add_ctrl(L"BUTTON", L"Папка", BS_PUSHBUTTON, 0, 598, 388, 60, 34, IDC_BTN_OPEN_FOLDER);

    // Лог
    g_app.edit_log = add_ctrl(L"EDIT", L"", ES_MULTILINE | ES_READONLY | ES_AUTOVSCROLL | WS_VSCROLL | ES_NOHIDESEL,
                              WS_EX_CLIENTEDGE, 14, 432, 644, 190, IDC_LOG, true);
    g_app.status = add_ctrl(L"STATIC", L"Готов", SS_LEFT | SS_SUNKEN, 0, 14, 630, 644, 22, IDC_STATUS);

    // Значения из конфига
    set_text(g_app.edit_cpu, g_app.cfg_cpu);
    set_text(g_app.edit_mem, g_app.cfg_mem);
    set_text(g_app.edit_res, g_app.cfg_res);
    set_text(g_app.edit_dpi, g_app.cfg_dpi);
    set_text(g_app.edit_apk, g_app.cfg_apk);
    set_check(g_app.chk_restart, g_app.cfg_restart);
    set_check(g_app.chk_game, g_app.cfg_game);
    set_check(g_app.chk_gpu, g_app.cfg_gpu);
    set_check(g_app.chk_prio, g_app.cfg_prio);
    set_check(g_app.chk_power, g_app.cfg_power);
    {
        const std::string pn = to_lower(w2a(g_app.cfg_profile));
        int sel = 0;
        for (int i = 0; i < 6; ++i) {
            wchar_t buf[32];
            SendMessageW(g_app.combo_profile, CB_GETLBTEXT, i, reinterpret_cast<LPARAM>(buf));
            if (to_lower(w2a(buf)) == pn) sel = i;
        }
        combo_sel(g_app.combo_profile, sel);
    }

    DragAcceptFiles(hwnd, TRUE);
    if (!g_app.ldconsole.empty()) set_text(g_app.edit_ld, g_app.ldconsole);

    log_line("SO2Boost запущен. Железо: " + std::to_string(host_logical_cores()) + " ядер, " +
             std::to_string(host_ram_mb() / 1024) + " ГБ ОЗУ.");
    autodetect_ld(true);
    if (g_app.instances.empty() && !g_app.ldconsole.empty()) {
        log_line("Экземпляры не найдены — проверьте путь к ldconsole.exe.");
    }
}

}  // namespace

int run_gui(HINSTANCE hinst, int show_cmd) {
    INITCOMMONCONTROLSEX icc;
    icc.dwSize = sizeof(icc);
    icc.dwICC = ICC_STANDARD_CLASSES;
    InitCommonControlsEx(&icc);

    load_config();

    WNDCLASSEXW wc;
    ZeroMemory(&wc, sizeof(wc));
    wc.cbSize = sizeof(wc);
    wc.lpfnWndProc = wnd_proc;
    wc.hInstance = hinst;
    wc.hCursor = LoadCursorW(nullptr, IDC_ARROW);
    wc.hbrBackground = reinterpret_cast<HBRUSH>(COLOR_BTNFACE + 1);
    wc.lpszClassName = kClassName;
    wc.hIcon = LoadIconW(hinst, MAKEINTRESOURCEW(IDI_APP));
    wc.hIconSm = wc.hIcon;
    if (!RegisterClassExW(&wc)) return 1;

    const DWORD style = WS_OVERLAPPED | WS_CAPTION | WS_SYSMENU | WS_MINIMIZEBOX;
    RECT rc = {0, 0, 672, 664};
    AdjustWindowRectEx(&rc, style, FALSE, 0);
    const int w = rc.right - rc.left, h = rc.bottom - rc.top;
    HWND hwnd = CreateWindowExW(0, kClassName, L"SO2Boost — ускорение Standoff 2 в LDPlayer 14", style,
                                CW_USEDEFAULT, CW_USEDEFAULT, w, h, nullptr, nullptr, hinst, nullptr);
    if (!hwnd) return 1;

    create_controls(hwnd);
    ShowWindow(hwnd, show_cmd);
    UpdateWindow(hwnd);

    MSG msg;
    while (GetMessageW(&msg, nullptr, 0, 0) > 0) {
        if (!IsDialogMessageW(hwnd, &msg)) {
            TranslateMessage(&msg);
            DispatchMessageW(&msg);
        }
    }
    if (g_app.font) DeleteObject(g_app.font);
    if (g_app.font_mono) DeleteObject(g_app.font_mono);
    return static_cast<int>(msg.wParam);
}

}  // namespace so2
