// util_win.cpp — реализация Win32-утилит.
#include "util_win.h"

#include <psapi.h>
#include <shellapi.h>
#include <tlhelp32.h>

#include <algorithm>
#include <cstdio>

namespace so2 {

// ------------------------------------------------------------------ строки

std::wstring utf8_to_wide(const std::string& s) {
    if (s.empty()) return std::wstring();
    const int n = MultiByteToWideChar(CP_UTF8, 0, s.data(), static_cast<int>(s.size()), nullptr, 0);
    if (n <= 0) return std::wstring();
    std::wstring out(static_cast<size_t>(n), L'\0');
    MultiByteToWideChar(CP_UTF8, 0, s.data(), static_cast<int>(s.size()), &out[0], n);
    return out;
}

std::string wide_to_utf8(const std::wstring& s) {
    if (s.empty()) return std::string();
    const int n = WideCharToMultiByte(CP_UTF8, 0, s.data(), static_cast<int>(s.size()), nullptr, 0,
                                      nullptr, nullptr);
    if (n <= 0) return std::string();
    std::string out(static_cast<size_t>(n), '\0');
    WideCharToMultiByte(CP_UTF8, 0, s.data(), static_cast<int>(s.size()), &out[0], n, nullptr,
                        nullptr);
    return out;
}

std::string ansi_to_utf8(const std::string& s) {
    if (s.empty()) return std::string();
    const int n = MultiByteToWideChar(CP_ACP, 0, s.data(), static_cast<int>(s.size()), nullptr, 0);
    if (n <= 0) return s;
    std::wstring w(static_cast<size_t>(n), L'\0');
    MultiByteToWideChar(CP_ACP, 0, s.data(), static_cast<int>(s.size()), &w[0], n);
    return wide_to_utf8(w);
}

std::wstring quote_arg(const std::wstring& s) {
    if (!s.empty() && s.find_first_of(L" \t\n\v\"") == std::wstring::npos) return s;
    std::wstring out = L"\"";
    for (size_t i = 0; i < s.size(); ++i) {
        size_t backslashes = 0;
        while (i < s.size() && s[i] == L'\\') {
            ++backslashes;
            ++i;
        }
        if (i == s.size()) {
            out.append(backslashes * 2, L'\\');
            break;
        }
        if (s[i] == L'"') {
            out.append(backslashes * 2 + 1, L'\\');
            out.push_back(L'"');
        } else {
            out.append(backslashes, L'\\');
            out.push_back(s[i]);
        }
    }
    out.push_back(L'"');
    return out;
}

// ------------------------------------------------------------------ файлы

std::wstring exe_path_wide() {
    wchar_t buf[MAX_PATH * 2];
    const DWORD n = GetModuleFileNameW(nullptr, buf, static_cast<DWORD>(std::size(buf)));
    if (n == 0) return std::wstring();
    return std::wstring(buf, n);
}

std::string exe_path_utf8() { return wide_to_utf8(exe_path_wide()); }

std::wstring exe_dir_wide() {
    std::wstring p = exe_path_wide();
    const size_t pos = p.find_last_of(L"\\/");
    return pos == std::wstring::npos ? std::wstring() : p.substr(0, pos);
}

std::string exe_dir_utf8() { return wide_to_utf8(exe_dir_wide()); }

bool file_exists(const std::wstring& path) {
    const DWORD a = GetFileAttributesW(path.c_str());
    return a != INVALID_FILE_ATTRIBUTES && !(a & FILE_ATTRIBUTE_DIRECTORY);
}

bool dir_exists(const std::wstring& path) {
    const DWORD a = GetFileAttributesW(path.c_str());
    return a != INVALID_FILE_ATTRIBUTES && (a & FILE_ATTRIBUTE_DIRECTORY);
}

bool read_file(const std::wstring& path, std::string& out) {
    HANDLE h = CreateFileW(path.c_str(), GENERIC_READ, FILE_SHARE_READ | FILE_SHARE_WRITE, nullptr,
                           OPEN_EXISTING, FILE_ATTRIBUTE_NORMAL, nullptr);
    if (h == INVALID_HANDLE_VALUE) return false;
    LARGE_INTEGER size;
    if (!GetFileSizeEx(h, &size) || size.QuadPart > 8 * 1024 * 1024) {
        CloseHandle(h);
        return false;
    }
    out.resize(static_cast<size_t>(size.QuadPart));
    DWORD read = 0;
    const BOOL ok = size.QuadPart == 0 || ReadFile(h, &out[0], static_cast<DWORD>(out.size()), &read, nullptr);
    CloseHandle(h);
    if (!ok) return false;
    out.resize(read);
    return true;
}

bool write_file(const std::wstring& path, const std::string& data) {
    HANDLE h = CreateFileW(path.c_str(), GENERIC_WRITE, 0, nullptr, CREATE_ALWAYS,
                           FILE_ATTRIBUTE_NORMAL, nullptr);
    if (h == INVALID_HANDLE_VALUE) return false;
    DWORD written = 0;
    const BOOL ok = data.empty() || WriteFile(h, data.data(), static_cast<DWORD>(data.size()), &written, nullptr);
    CloseHandle(h);
    return ok && written == data.size();
}

static void list_exe_rec(const std::wstring& dir, int depth, std::vector<std::wstring>& out,
                         size_t max_out) {
    if (depth < 0 || out.size() >= max_out) return;
    WIN32_FIND_DATAW fd;
    HANDLE h = FindFirstFileW((dir + L"\\*").c_str(), &fd);
    if (h == INVALID_HANDLE_VALUE) return;
    do {
        if (fd.dwFileAttributes & FILE_ATTRIBUTE_DIRECTORY) {
            const std::wstring name = fd.cFileName;
            if (name == L"." || name == L"..") continue;
            if (depth > 0) list_exe_rec(dir + L"\\" + name, depth - 1, out, max_out);
            continue;
        }
        std::wstring name = fd.cFileName;
        std::wstring ln = name;
        std::transform(ln.begin(), ln.end(), ln.begin(), towlower);
        if (ln.size() > 4 && ln.compare(ln.size() - 4, 4, L".exe") == 0) {
            const std::wstring full = dir + L"\\" + name;
            if (ln == L"ldconsole.exe" || ln == L"dnconsole.exe") out.insert(out.begin(), full);
            else out.push_back(full);
            if (out.size() >= max_out) break;
        }
    } while (FindNextFileW(h, &fd));
    FindClose(h);
}

std::vector<std::wstring> list_exe_files(const std::wstring& dir, int max_depth) {
    std::vector<std::wstring> out;
    list_exe_rec(dir, max_depth, out, 4000);
    return out;
}

// --------------------------------------------------------------- процессы

static std::wstring make_pipe_cmd(const std::wstring& cmdline) {
    // cmd /d /s /c "..." — /s снимает внешние кавычки, поэтому оборачиваем
    // всю строку ещё в одни кавычки. chcp 65001 переводит вывод дочерних
    // консольных программ в UTF-8 (нужно для имён экземпляров на кириллице,
    // китайском и т.п.).
    return L"cmd.exe /d /s /c \"chcp 65001>nul & " + cmdline + L"\"";
}

static bool is_valid_utf8(const std::string& s) {
    size_t i = 0, n = s.size();
    while (i < n) {
        const unsigned char c = static_cast<unsigned char>(s[i]);
        if (c < 0x80) { ++i; continue; }
        size_t extra = 0;
        unsigned cp = 0;
        if ((c & 0xE0) == 0xC0) { extra = 1; cp = c & 0x1F; }
        else if ((c & 0xF0) == 0xE0) { extra = 2; cp = c & 0x0F; }
        else if ((c & 0xF8) == 0xF0) { extra = 3; cp = c & 0x07; }
        else return false;
        if (i + extra >= n) return false;
        for (size_t k = 1; k <= extra; ++k) {
            const unsigned char cc = static_cast<unsigned char>(s[i + k]);
            if ((cc & 0xC0) != 0x80) return false;
            cp = (cp << 6) | (cc & 0x3F);
        }
        if ((extra == 1 && cp < 0x80) || (extra == 2 && cp < 0x800) ||
            (extra == 3 && cp < 0x10000) || cp > 0x10FFFF) return false;
        i += extra + 1;
    }
    return true;
}

static std::string decode_console_output(const std::string& raw) {
    if (is_valid_utf8(raw)) return raw;
    // Старый код возврата: вывод в кодировке OEM -> UTF-8.
    if (raw.empty()) return raw;
    const int n = MultiByteToWideChar(CP_OEMCP, 0, raw.data(), static_cast<int>(raw.size()), nullptr, 0);
    if (n <= 0) return raw;
    std::wstring w(static_cast<size_t>(n), L'\0');
    MultiByteToWideChar(CP_OEMCP, 0, raw.data(), static_cast<int>(raw.size()), &w[0], n);
    return wide_to_utf8(w);
}

// Запускает `cmdline` и возвращает читающий конец stdout (или INVALID).
static HANDLE spawn_with_pipe(const std::wstring& cmdline, PROCESS_INFORMATION& pi,
                              DWORD& error_out) {
    SECURITY_ATTRIBUTES sa;
    ZeroMemory(&sa, sizeof(sa));
    sa.nLength = sizeof(sa);
    sa.bInheritHandle = TRUE;

    HANDLE rd = nullptr, wr = nullptr;
    if (!CreatePipe(&rd, &wr, &sa, 65536)) {
        error_out = GetLastError();
        return nullptr;
    }
    SetHandleInformation(rd, HANDLE_FLAG_INHERIT, 0);

    // stdin = NUL, чтобы дочерний cmd.exe не ждал ввода.
    HANDLE nul = CreateFileW(L"NUL", GENERIC_READ, FILE_SHARE_READ | FILE_SHARE_WRITE, &sa,
                             OPEN_EXISTING, FILE_ATTRIBUTE_NORMAL, nullptr);
    if (nul == INVALID_HANDLE_VALUE) nul = nullptr;

    STARTUPINFOW si;
    ZeroMemory(&si, sizeof(si));
    si.cb = sizeof(si);
    si.dwFlags = STARTF_USESTDHANDLES | STARTF_USESHOWWINDOW;
    si.wShowWindow = SW_HIDE;
    si.hStdOutput = wr;
    si.hStdError = wr;
    si.hStdInput = nul;

    std::wstring cmd = make_pipe_cmd(cmdline);
    std::vector<wchar_t> buf(cmd.begin(), cmd.end());
    buf.push_back(L'\0');

    ZeroMemory(&pi, sizeof(pi));
    const BOOL ok = CreateProcessW(nullptr, buf.data(), nullptr, nullptr, TRUE, CREATE_NO_WINDOW, nullptr,
                                   nullptr, &si, &pi);
    const DWORD err = ok ? 0 : GetLastError();
    CloseHandle(wr);
    if (nul && nul != INVALID_HANDLE_VALUE) CloseHandle(nul);
    if (!ok) {
        CloseHandle(rd);
        error_out = err;
        return nullptr;
    }
    error_out = 0;
    return rd;
}

bool run_capture(const std::wstring& cmdline, std::string& output, DWORD& exit_code,
                 DWORD timeout_ms, bool* timed_out) {
    output.clear();
    exit_code = static_cast<DWORD>(-1);
    if (timed_out) *timed_out = false;

    PROCESS_INFORMATION pi;
    DWORD err = 0;
    HANDLE rd = spawn_with_pipe(cmdline, pi, err);
    if (!rd) return false;

    std::string raw;
    const DWORD start = GetTickCount();
    char buf[4096];
    bool killed = false;

    // Читаем через PeekNamedPipe, чтобы не блокироваться навсегда.
    bool running = true;
    while (running) {
        DWORD avail = 0;
        if (PeekNamedPipe(rd, nullptr, 0, nullptr, &avail, nullptr) && avail > 0) {
            DWORD got = 0;
            const DWORD want = std::min<DWORD>(avail, sizeof(buf));
            if (!ReadFile(rd, buf, want, &got, nullptr) || got == 0) break;
            raw.append(buf, got);
            continue;
        }
        const DWORD wr = WaitForSingleObject(pi.hProcess, 30);
        if (wr == WAIT_OBJECT_0) {
            // процесс завершился: дочитываем остаток пайпа
            for (;;) {
                DWORD got = 0;
                if (!PeekNamedPipe(rd, nullptr, 0, nullptr, &avail, nullptr) || avail == 0) break;
                const DWORD want = std::min<DWORD>(avail, sizeof(buf));
                if (!ReadFile(rd, buf, want, &got, nullptr) || got == 0) break;
                raw.append(buf, got);
            }
            running = false;
            break;
        }
        if (timeout_ms != INFINITE && GetTickCount() - start > timeout_ms) {
            TerminateProcess(pi.hProcess, 1);
            if (timed_out) *timed_out = true;
            killed = true;
            running = false;
            break;
        }
    }

    if (killed) WaitForSingleObject(pi.hProcess, 2000);
    GetExitCodeProcess(pi.hProcess, &exit_code);
    CloseHandle(pi.hThread);
    CloseHandle(pi.hProcess);
    CloseHandle(rd);

    output = decode_console_output(raw);
    return true;
}

bool run_wait(const std::wstring& cmdline, DWORD& exit_code, DWORD timeout_ms, bool* timed_out) {
    std::string ignored;
    return run_capture(cmdline, ignored, exit_code, timeout_ms, timed_out);
}

bool shell_open(const std::wstring& target) {
    SHELLEXECUTEINFOW sei;
    ZeroMemory(&sei, sizeof(sei));
    sei.cbSize = sizeof(sei);
    sei.fMask = SEE_MASK_NOASYNC | SEE_MASK_FLAG_NO_UI;
    sei.lpVerb = L"open";
    sei.lpFile = target.c_str();
    sei.nShow = SW_SHOWNORMAL;
    return ShellExecuteExW(&sei) != FALSE;
}

bool process_image_path(DWORD pid, std::wstring& out) {
    HANDLE h = OpenProcess(PROCESS_QUERY_LIMITED_INFORMATION, FALSE, pid);
    if (!h) return false;
    wchar_t buf[MAX_PATH * 2];
    DWORD n = static_cast<DWORD>(std::size(buf));
    const BOOL ok = QueryFullProcessImageNameW(h, 0, buf, &n);
    CloseHandle(h);
    if (!ok) return false;
    out.assign(buf, n);
    return true;
}

bool set_process_priority(DWORD pid, DWORD priority_class) {
    HANDLE h = OpenProcess(PROCESS_SET_INFORMATION, FALSE, pid);
    if (!h) return false;
    const BOOL ok = SetPriorityClass(h, priority_class);
    CloseHandle(h);
    return ok != FALSE;
}

bool process_alive(DWORD pid) {
    HANDLE h = OpenProcess(SYNCHRONIZE | PROCESS_QUERY_LIMITED_INFORMATION, FALSE, pid);
    if (!h) return false;
    const DWORD wr = WaitForSingleObject(h, 0);
    CloseHandle(h);
    return wr == WAIT_TIMEOUT;
}

// ------------------------------------------------------------------ железо

unsigned host_logical_cores() {
    SYSTEM_INFO si;
    GetSystemInfo(&si);
    unsigned n = si.dwNumberOfProcessors;
    return n == 0 ? 1 : n;
}

unsigned long long host_ram_mb() {
    MEMORYSTATUSEX ms;
    ZeroMemory(&ms, sizeof(ms));
    ms.dwLength = sizeof(ms);
    if (!GlobalMemoryStatusEx(&ms)) return 0;
    return static_cast<unsigned long long>(ms.ullTotalPhys / (1024ull * 1024ull));
}

// ------------------------------------------------------------------ реестр

bool reg_get_string(HKEY root, const std::wstring& subkey, const std::wstring& name,
                    std::wstring& out) {
    HKEY h = nullptr;
    if (RegOpenKeyExW(root, subkey.c_str(), 0, KEY_READ, &h) != ERROR_SUCCESS) return false;
    DWORD type = 0, size = 0;
    LONG r = RegQueryValueExW(h, name.c_str(), nullptr, &type, nullptr, &size);
    if (r != ERROR_SUCCESS || (type != REG_SZ && type != REG_EXPAND_SZ) || size == 0) {
        RegCloseKey(h);
        return false;
    }
    std::wstring buf(size / sizeof(wchar_t), L'\0');
    r = RegQueryValueExW(h, name.c_str(), nullptr, &type, reinterpret_cast<LPBYTE>(&buf[0]), &size);
    RegCloseKey(h);
    if (r != ERROR_SUCCESS) return false;
    buf.resize(wcslen(buf.c_str()));
    out = buf;
    return true;
}

bool reg_set_string(HKEY root, const std::wstring& subkey, const std::wstring& name,
                    const std::wstring& value) {
    HKEY h = nullptr;
    if (RegCreateKeyExW(root, subkey.c_str(), 0, nullptr, 0, KEY_SET_VALUE, nullptr, &h, nullptr) !=
        ERROR_SUCCESS) {
        return false;
    }
    const LONG r = RegSetValueExW(h, name.c_str(), 0, REG_SZ,
                                  reinterpret_cast<const BYTE*>(value.c_str()),
                                  static_cast<DWORD>((value.size() + 1) * sizeof(wchar_t)));
    RegCloseKey(h);
    return r == ERROR_SUCCESS;
}

bool reg_delete_value(HKEY root, const std::wstring& subkey, const std::wstring& name) {
    HKEY h = nullptr;
    if (RegOpenKeyExW(root, subkey.c_str(), 0, KEY_SET_VALUE, &h) != ERROR_SUCCESS) return false;
    const LONG r = RegDeleteValueW(h, name.c_str());
    RegCloseKey(h);
    return r == ERROR_SUCCESS;
}

}  // namespace so2
