// gui.h — интерфейс GUI SO2Boost (Win32, без внешних библиотек).
#pragma once

#include "core.h"
#include "ops.h"

namespace so2 {

// Точка входа GUI. Возвращает код выхода процесса.
int run_gui(HINSTANCE hinst, int show_cmd);

// Точка входа консольного режима (so2boost.exe --cli ...).
int run_cli(int argc, wchar_t** argv);

}  // namespace so2
