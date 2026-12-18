<p align="center"><img src="assets/icon.png" width="128" alt="SO2Boost"></p>

# SO2Boost — ускорение Standoff 2 в LDPlayer 14

Небольшая нативная программа для Windows (C++17, Win32 API, **без внешних библиотек**),
которая настраивает эмулятор **LDPlayer 14** так, чтобы **Standoff 2** (`com.axlebolt.standoff2`)
работал с максимально стабильным FPS: подбирает ядра/память/разрешение экземпляра под ваше
железо, назначает эмулятору дискретную GPU, поднимает приоритет процессов и запускает игру.

> Готовый файл: **[`dist/so2boost.exe`](dist/so2boost.exe)** (x64, Windows 10/11, ~1 МБ, один файл).
> Это обычная программа-настройщик: она ничего не внедряет в игру и не меняет её файлы —
> только управляет эмулятором через официальный `ldconsole.exe` и настройками Windows.

---

## Что именно делает программа (и почему это поднимает FPS)

| Шаг | Что делает | Зачем |
|---|---|---|
| 1. Профиль производительности | `ldconsole modify --index N --cpu K --memory M --resolution WxH,DPI` | LDPlayer по умолчанию часто получает 2 ядра/2 ГБ и FullHD. 4 ядра + 4 ГБ + 1280×720 дают основной прирост FPS в Standoff 2 |
| 2. Перезапуск экземпляра | `ldconsole quit` → `modify` → `launch` | Настройки LDPlayer применяются только после полного перезапуска |
| 3. GPU-предпочтение Windows | `HKCU\Software\Microsoft\DirectX\UserGpuPreferences` → `GpuPreference=2;` для `dnplayer.exe` и `*BoxHeadless.exe` | На ноутбуках с двумя видеокартами эмулятор часто запускается на встроенной графике. Запись = «Параметры графики → Высокая производительность» |
| 4. Приоритет CPU | `SetPriorityClass(HIGH_PRIORITY_CLASS)` для процессов эмулятора | Меньше просадок от фоновых задач |
| 5. Схема питания (опция) | `powercfg /setactive` → «Высокая производительность» | Ноутбуки не сбрасывают частоты CPU |
| 6. Запуск игры | `ldconsole runapp --index N --packagename com.axlebolt.standoff2` | Сразу открывает Standoff 2; если игра не установлена — подскажет и не будет падать |

Автоподбор профиля учитывает железо: не отдаёт эмулятору больше половины ядер и разумную долю
ОЗУ, а на слабых ПК сразу ставит 1280×720 (главный рычаг FPS в эмуляторе).

### Про «игроки одного цвета» и «чит для лдплеера14»

Честно: сделать всех игроков одного цвета (это по сути wallhack/ESP-подсветка моделей), как и
любой чит (аимбот, вх, спидхак), **нельзя без обхода античита и вмешательства в память игры**.
Это нарушает правила Standoff 2 (бан аккаунта) и правила Google Play, поэтому такой функции
здесь нет и не будет. Вместо этого SO2Boost делает легальную вещь — выжимает максимум FPS из
эмулятора, чтобы стрелять было комфортнее. Если нужен именно чит — это к другим инструментам,
я в этом не помогу.

---

## Быстрый старт

1. Установите **LDPlayer 14** и **Standoff 2** (через LD Store / Google Play внутри эмулятора).
2. Скопируйте `dist/so2boost.exe` в любую папку и запустите (права администратора не нужны).
3. Программа сама найдёт `ldconsole.exe` (C:\LDPlayer\LDPlayer14, D:\…, соседние папки, реестр
   окружения, быстрый обход дисков). Если не нашла — нажмите **«Обзор…»** и укажите
   `...\LDPlayer14\ldconsole.exe` (или перетащите файл в окно).
4. Выберите экземпляр и профиль:
   - `auto` — под ваше железо (рекомендуется);
   - `fps` — максимум FPS: 4 ядра, до 4 ГБ, 1280×720;
   - `balanced` — 2 ядра, 2 ГБ, 1280×720;
   - `quality` — 4 ядра, до 4 ГБ, 1920×1080;
   - `weak` — слабый ПК: 2 ядра, 1 ГБ, 1280×720;
   - `custom` — поля CPU/RAM/экран/DPI вручную (0 = не менять).
5. Нажмите **«Буст + запуск Standoff 2»**. В логе будут все шаги; настройки сохраняются в
   `so2boost.ini` рядом с exe.

После буста в самой игре: **Настройки → Видео** — графика на минимум, целевой FPS = 120.
В LDPlayer: **Настройки → Игра** — «Высокий FPS» 120.

### Скриншот окна

Соберите и запустите на Windows — окно 672×664: путь к `ldconsole.exe`, список экземпляров,
профиль, галочки опций, поле APK, кнопки действий и лог.

---

## Консольный режим (для скриптов и ярлыков)

```bat
so2boost.exe --cli detect
so2boost.exe --cli profiles
so2boost.exe --cli boost --index 0 --profile fps
so2boost.exe --cli boost --profile auto --cpu 4 --memory 4096 --resolution 1280x720 --dpi 240
so2boost.exe --cli boost --no-game --no-restart
so2boost.exe --cli boost --apk "D:\Downloads\standoff2.apk" --power
```

Опции `boost`: `--ldconsole <путь>`, `--index N`, `--profile auto|fps|balanced|quality|weak`,
`--cpu 1-4`, `--memory 256..8192`, `--resolution ШxВ`, `--dpi N`, `--no-restart`, `--no-game`,
`--no-gpu`, `--no-priority`, `--power`, `--apk <файл>`, `--timeout <сек>`.
Запуск `so2boost.exe --cli` из консоли прикрепляет вывод к ней; из проводника — откроет своё
консольное окно.

---

## Сборка из исходников

Исходники: `src/` (портируемое ядро `core.h` + Win32-часть), `tests/` (юнит-тесты ядра),
`assets/` (иконка), `scripts/` (сборка), `dist/` (готовый exe).

| Способ | Команда | Что нужно |
|---|---|---|
| **MSVC** (рекомендуется на Windows) | `scripts\build_windows.bat` из «x64 Native Tools Command Prompt» | Visual Studio Build Tools 2019/2022 |
| **MinGW-w64** | `scripts\build_mingw.bat` | MSYS2 / MinGW-w64 x86_64 |
| **CMake** | `cmake -S . -B build-cmake -A x64 && cmake --build build-cmake --config Release` | CMake ≥ 3.16 + MSVC/MinGW |
| **Кросс-сборка из Linux/macOS** | `ZIG=/path/to/zig ./scripts/build_cross_zig.sh` | [Zig](https://ziglang.org) (llvm-mingw, UCRT, статический CRT) |
| **Тесты ядра** (любая ОС) | `./tests/run_tests.sh` или `g++ -std=c++17 tests/test_core.cpp` | g++/clang |

Зависимости exe: только системные Windows DLL (`kernel32`, `user32`, `gdi32`, `comctl32`,
`comdlg32`, `shell32`, `advapi32`, UCRT `api-ms-win-crt-*`). Visual C++ Redistributable **не нужен**.

---

## Как это работает внутри (для любопытных)

- `ldconsole.exe list2` → строки `index,title,top_hwnd,bound_hwnd,running,pid,vbox_pid,width,height,dpi`;
  парсер в `core.h` устойчив к запятым в имени экземпляра и к мусорным строкам.
- `ldconsole.exe modify` принимает `--cpu 1..4`, `--memory 256|512|768|1024|1536|2048|4096|8192`,
  `--resolution W,H,DPI`. Ядро не отправляет в команду некорректные значения.
- Вывод консольных утилит читается через pipe с `chcp 65001` (UTF-8) и таймаутами — программа
  не зависнет, если `ldconsole`/`adb` задумаются.
- Проверка «установлен ли Standoff 2» — через `adb` (порты `5555+index*2` и `5554+index*2`),
  с мягким фолбэком: если adb нет, просто отправляется `runapp` и пишется подсказка.
- GPU-предпочтение пишется только в `HKCU` (текущий пользователь), существующие поля записи
  (`AutoHDREnable` и т.п.) сохраняются; повторный запуск не дублирует записи.
- Интерфейс — чистый Win32: `EDIT`, `COMBOBOX`, `BUTTON`, `ListView` не нужен; шрифт Segoe UI,
  DPI-aware манифест, drag&drop файлов `ldconsole.exe`/`.apk` в окно.

## Структура репозитория

```
src/
  core.h        портируемое ядро: парсер list2, INI, профили, аргументы modify (без WinAPI)
  util_win.h/.cpp   процессы с захватом вывода, строки UTF-8/UTF-16/OEM, файлы, реестр, железо
  ldplayer.h/.cpp   поиск ldconsole.exe/adb, list2/launch/quit/modify/runapp/installapp, GPU-pref
  ops.h/.cpp        сценарий буста, схема питания, приоритеты
  gui.h/.cpp        окно Win32 + вся логика формы
  cli.cpp           консольный режим --cli detect|profiles|boost
  main.cpp          точка входа (GUI/CLI), ресурсы
  app.rc, app.manifest, resource.h
assets/app.ico, icon.png
tests/test_core.cpp + tests/run_tests.sh
scripts/build_windows.bat, build_mingw.bat, build_cross_zig.sh
dist/so2boost.exe   готовая сборка (x64, UCRT, статический CRT)
```

## Ограничения и безопасность

- Только Windows 10/11 x64; LDPlayer 14 (и 9 — те же команды `ldconsole`). Нужен включённый
  ADB в настройках LDPlayer для проверки установленной игры (необязательно).
- Смена разрешения/памяти применяется после перезапуска экземпляра — программа делает это сама.
- `powercfg` и запись в реестр — только для текущего пользователя; антивирус может спросить
  про запуск `powercfg`/изменение реестра (это штатные действия, не скрытые).
- Программа не читает и не пишет память игры, не эмулирует ввод, не обходит античит.
- Проект не аффилирован с Axlebolt или LDPlayer; названия приведены для совместимости.
- Лицензия: MIT (см. `LICENSE`).
