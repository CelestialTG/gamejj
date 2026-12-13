# AGENTS.md — инструкции проекта CUSTOMTAB

> Единый источник правил для людей и ИИ-агентов. Читать целиком перед любой задачей.
> Компаньон-файлы: [docs/CUSTOMTAB-stages.md](docs/CUSTOMTAB-stages.md) (этапы) ·
> [docs/CUSTOMTAB-decisions.md](docs/CUSTOMTAB-decisions.md) (решения) ·
> [docs/CUSTOMTAB-feasibility.md](docs/CUSTOMTAB-feasibility.md) (ограничения) ·
> [docs/skills/](docs/skills/) (технические конспекты) ·
> [docs/CUSTOMTAB-ANTI-REPEAT.md](docs/CUSTOMTAB-ANTI-REPEAT.md) (журнал ошибок A1–A22).

## 1. Что за проект

**CUSTOMTAB** — модульный Paper-плагин: TAB-лист, префиксы/группы, header/footer, Scoreboard,
BossBar, Nametags, собственный Image Engine (PNG/GIF → bitmap font → ресурспак), анимации,
диагностика. Позиционирование — «конкурент TAB, но со своим движком изображений и честной
диагностикой».

- Java-пакет: `com.customtab`. Артефакт: `CustomTAB-<version>.jar`.
- Ветка работы: `arena/af84b59f-gamejj` (только она; не переключаться).
- Текущий этап: **4 — Scoreboard/BossBar/Nametags**. Этапы 0–3 закрыты, кроме 2.9
  (builtin-хостинг пака ждёт публичного адреса, вопрос Q1) и 1.12a/1.13 (нужен живой сервер).
  Этапы 1 и 2 добиты в третьем проходе: сортировка TAB, вход/смена мира, TTL PAPI, версии пака,
  внешний хост, доставка, `pack list|use|send`. Журнал: `docs/CUSTOMTAB-audit-stage3.md`.

## 2. Стек и версии

| Параметр | Значение |
|---|---|
| Платформа | Paper, чистый API (без NMS/Paperweight до этапа 1.5) |
| Версия | Paper **1.21.11**, Java **21** (D1); 26.x — отдельный трек после этапа 1 |
| Сборка | Gradle (Kotlin DSL), `gradle build`; wrapper не коммитим — версия Gradle закреплена в CI |
| Зависимости | `compileOnly paper-api`; тесты: `paper-api` + JUnit 5 + Adventure |
| Текст | Adventure, MiniMessage **strict** через `MiniMessages` |
| Тесты | JUnit 5; ядро без Bukkit; MockBukkit — позже при необходимости |

## 3. Как проверять работу (важно)

1. **Локального JDK в рабочей среде нет.** Единственный компилятор — GitHub Actions
   (`.github/workflows/build.yml`, JDK 21 + Gradle 8.10.2).
2. Перед коммитом: самостоятельно просмотреть изменённые файлы на согласованность импортов,
   сигнатур и вызовов (компилятора нет).
3. После пуша: **проверить статус CI** (`gh run list`, `gh run watch`) и артефакт `CustomTAB-jar`.
4. Если CI красный — чинить до перехода к следующей задаче; не накапливать ошибки.
5. Тесты писать так, чтобы они были осмысленными без сервера: чистая логика — JUnit.

### 3.1 Как читать упавший CI (важно)

1. `gh run list --limit 1 --json databaseId` → id последнего прогона.
2. `gh run view <id> --json conclusion` → статус.
3. **Логи напрямую недоступны** (blob-хранилище не резолвится из песочницы), поэтому:
   `JOBID=$(gh api repos/CelestialTG/gamejj/actions/runs/<id>/jobs --jq '.jobs[0].id')` затем
   `gh api repos/CelestialTG/gamejj/check-runs/$JOBID/annotations --jq '.[].message'`.
4. В workflow шаг сборки печатает ошибки через `::error::` — они попадают в аннотации с
   `файл:строка`. По ним чинить; полный лог — только в UI GitHub.
5. Если падение не видно в аннотациях — добавить временный шаг-эхо, не гадать.

## 4. Железные правила кода

### Потоки
1. Main thread — единственное место для `World`, `Block`, сущностей, инвентарей, скорбордов,
   `WorldCreator`, `unloadWorld`, `teleport`.
2. Async — только файловый I/O, JDBC, HTTP, тяжёлая обработка изображений. В async-лямбды
   передавать только `Path`/`String`/`UUID`/иммутабельные данные, **никогда `Player`/`World`/`Inventory`**.
3. Возврат на main — `runTask`/колбэк `teleportAsync`/`openOnMain`.
4. `PlaceholderAPI` — **только main thread** (расширения не обязаны быть async-safe).
5. В `onDisable` шедулер уже не принимает задачи: финальные действия — синхронно.

### Жизненный цикл
6. Каждая периодическая задача хранится в поле и отменяется в `onDisable` и на конце матча/сессии.
7. Задачи сами прекращаются при выходе из ожидаемого состояния; никаких «висящих» тикеров.
8. В долгих мапах ключ — `UUID`; чистить на quit/kick/death/disable.
9. Модуль обязан быть независимым: падение/выключение одного не ломает остальные
   (`ModuleRegistry` это обеспечивает — не обходить).

### Текст и данные
10. Весь видимый текст — из конфигов (`tab/*.yml`), не хардкодить в коде.
11. Значения плейсхолдеров **экранируются** (`Escapes.escapeMarkup`) до подстановки в markup:
    имена игроков и PAPI-вывод не должны исполняться как MiniMessage.
12. MiniMessage — строгий; шаблоны валидируются при загрузке конфига, а не в рантайме.
13. Конфиг применяется только после полной валидации; при ошибке живёт предыдущая версия
    (снапшот + откат, `ConfigService`/`TabConfigService` — сохранять этот контракт).
14. Значения геймплея/оформления — из конфига с разумными дефолтами; ключи стабильные.

### Совместимость
15. Без `@Deprecated` API: константы `org.bukkit.GameRule`, `shouldGenerateBedrock()`,
    `keepSpawnLoaded(TriState)`, `Block#getBlockKey` — не использовать.
16. Опциональные интеграции (PAPI/LuckPerms/Vault) — только через `softdepend`/рефлексию,
    отсутствие не должно ломать плагин.
17. PAPI-синтаксис — с префиксом плагина (`%vault_balance%`), без префикса — только встроенные.

### Документация
18. Каждый этап обновляет: `docs/CUSTOMTAB-stages.md` (чекбоксы), отчёт `docs/CUSTOMTAB-report-stageN.md`,
    аудит `docs/CUSTOMTAB-audit-stageN.md`, `docs/CUSTOMTAB-ANTI-REPEAT.md` (классы ошибок этапа),
    этот файл (если меняются правила), README при изменении команд.
19. Задача не считается выполненной без обновлённого отчёта и чекбоксов.

## 5. Процесс этапов

1. Открыть `docs/CUSTOMTAB-stages.md`, взять первую незакрытую задачу текущего этапа.
2. Реализовать + тесты (чистая логика — обязательно).
3. Проверить себя по чек-листу раздела 6.
4. Обновить чекбоксы и отчёт, закоммитить, запушить, дождаться зелёного CI.
5. Перейти к следующей задаче; новый этап — только после DoD текущего.

## 6. Чек-лист перед сдачей

- [ ] Код компилируется в CI (импорты, сигнатуры, дженерики сведены вручную).
- [ ] Нет обращений к Bukkit из async; возврат на main есть.
- [ ] Все пути очистки: quit, kick, death, конец сессии, `onDisable`.
- [ ] Конфиг-ключи, на которые ссылается код, существуют или имеют дефолт.
- [ ] Тексты из конфигов; значения экранируются; MiniMessage strict проходит.
- [ ] Тесты покрывают новую чистую логику.
- [ ] Обновлены stages/отчёт.
- [ ] CI зелёный, артефакт собран.

## 7. Карта кода

```
src/main/java/com/customtab/
├── CustomTabPlugin.java        вход: сервисы, реестр модулей, команда
├── core/                       Module, ModuleHealth, ModuleRegistry, AbstractModule (без Bukkit)
├── config/                     RootConfig, ConfigValidator/Service, TabConfigService,
│                               TabConfigValidator, YamlFile, ConfigException
├── render/                     Part, LineTemplate, TemplateRenderer, PlaceholderResolver,
│                               MiniMessages, Escapes (без Bukkit, кроме MiniMessages)
├── tab/                        TabModule, HeaderFooterEngine, TabContext, Group, GroupRegistry,
│                               PlayerSorter
├── integrations/               PlaceholderApiHook (рефлексия)
└── command/                    CustomTabCommand
src/main/resources/             plugin.yml, config.yml, tab/{header,footer,groups}.yml
src/test/java/com/customtab/    core/, config/, render/, tab/
```

## 8. Роутинг к техническим конспектам

| Когда задача про… | Смотреть |
|---|---|
| Одноразовые миры/арены, `WorldCreator` | `docs/skills/paper-disposable-world.md` |
| PvP-тег, атрибуция урона | `docs/skills/paper-combat-tag.md` |
| Chest-GUI, магазины, защита от дюпа | `docs/skills/paper-chest-gui.md` |
| SQLite/персистентность | `docs/skills/paper-sqlite-repository.md` |
| Каркас плагина, PDC, Adventure, конфиг | `docs/skills/minecraft-plugin-dev.md` |
| Тесты (JUnit/MockBukkit/CI) | `docs/skills/minecraft-testing.md` |
| Архитектура геймплея, изоляция модулей | `docs/skills/minecraft-plugin-development.md` |

## 9. Текущее состояние (обновлять при каждом этапе)

| Этап | Статус | Отчёт |
|---|---|---|
| 0 — Каркас | ✅ закрыт + быстрый аудит (без дефектов) | `docs/CUSTOMTAB-audit-quick-0-1.md` |
| 1 — Core TAB | ✅ + аудит: 6 дефектов исправлено, CI зелёный | `docs/CUSTOMTAB-audit-stage1.md` |
| 2 — Image & Pack | 🔄 2.1–2.7, 2.12 + аудит (8 дефектов); остались хостинг/версии/доставка | `docs/CUSTOMTAB-audit-stage2.md` |
| 3 — Анимации/пресеты | ✅ 3.1, 3.2, 3.4–3.7 + аудит (15 дефектов); 3.3 ждёт доставки пака, 3.8 — замер | `docs/CUSTOMTAB-audit-stage3.md`, `docs/CUSTOMTAB-report-stage3.md` |
| 4 — Scoreboard/BossBar/Nametags | ⏳ не начат | — |
| 5 — Диагностика/профайлер/API | ⏳ не начат | — |
| 6 — 1.0 | ⏳ не начат | — |
