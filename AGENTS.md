# AGENTS.md — навигатор по скиллам проекта

> Этот файл — «карта в голове»: что читать перед какой задачей.
> Полные конспекты лежат в [`docs/skills/`](docs/skills/). Источники — внешние репозитории скиллов (см. ссылки в каждом конспекте).
> Правило: **перед написанием кода по теме — открыть соответствующий конспект и свериться с ним**, а не вспоминать по памяти.

## О проекте

**CUSTOMTAB** — модульный Paper-плагин: TAB-лист, префиксы/группы, header/footer, Scoreboard, BossBar, Nametags, собственный Image Engine (PNG/GIF → bitmap font → ресурспак), анимации, диагностика. Позиционирование — «конкурент TAB, но со своим движком изображений».

- Полное ТЗ: см. историю проекта.
- Оценка реализуемости, ограничения клиента и пересмотренный roadmap: [`docs/CUSTOMTAB-feasibility.md`](docs/CUSTOMTAB-feasibility.md).
- Решения по открытым вопросам (пакетный слой, целевые версии Paper) фиксировать в `docs/CUSTOMTAB-decisions.md` по мере принятия.

Применимые конспекты: `paper-chest-gui` (админ-меню), `paper-sqlite-repository` (если появится персистентность), `minecraft-plugin-development` (архитектура модулей и фаз), `minecraft-testing` (JUnit/MockBukkit), `minecraft-plugin-dev` (каркас).

## Целевой стек проекта

| Параметр | Значение |
|---|---|
| Платформа | **Paper** (Paper API, без Paperweight/NMS, пока не доказана необходимость) |
| Версии | Paper **1.21.11** и **26.3** — шаблоны должны компилироваться на обеих |
| Java | **21** (toolchain) |
| Сборка | Gradle **Kotlin DSL** (`build.gradle.kts`), Shadow для shade |
| Зависимость | `compileOnly 'io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT'` |
| Тесты | JUnit 5; ядро логики без Bukkit; MockBukkit — для событий/команд/инвентаря |
| Профиль игры | Мини-игры / PvP-арены / дуэли: одноразовые миры, combat tag, chest-GUI, SQLite-статистика |

---

## Таблица роутинга: задача → скилл

| Когда задача про… | Смотреть конспект | Ключевое |
|---|---|---|
| Одноразовые миры, арены с ресетом, `WorldCreator`, void-генератор, копирование/удаление папок миров | [`docs/skills/paper-disposable-world.md`](docs/skills/paper-disposable-world.md) | swap vs in-place; `.copying`/`.deleting`; `dimensions/minecraft/<name>` на 26.x |
| PvP-тег, запрет побега из боя, блокировка команд/телепортов в бою, «кто нанёс урон» (стрелы/зелья/TNT/кристаллы/якоря/волки) | [`docs/skills/paper-combat-tag.md`](docs/skills/paper-combat-tag.md) | ядро без Bukkit; матрица атрибуции урона; kick/quit различие |
| Меню-сундуки, магазины, пагинация, защита от дюпа в GUI | [`docs/skills/paper-chest-gui.md`](docs/skills/paper-chest-gui.md) | один `GuiListener`; отмена shift/номеров/драга; ревалидация каждого клика |
| Сохранение данных игроков, статистика, рейтинг, миграции схемы | [`docs/skills/paper-sqlite-repository.md`](docs/skills/paper-sqlite-repository.md) | одно соединение WAL; `user_version`; write-behind; синхронный flush в `onDisable` |
| Базовый каркас плагина: `plugin.yml`, команды, слушатели, PDC, Adventure, планировщики, Vault | [`docs/skills/minecraft-plugin-dev.md`](docs/skills/minecraft-plugin-dev.md) | `api-version: '1.21'`; `ignoreCancelled`; main-thread границы |
| Автотесты: JUnit, MockBukkit, GameTests, CI | [`docs/skills/minecraft-testing.md`](docs/skills/minecraft-testing.md) | логика тестируется без сервера; `performTicks`; GitHub Actions |
| Архитектура геймплея: фазы матча, команды, киты, арены, профили, перки, квесты, экономика | [`docs/skills/minecraft-plugin-development.md`](docs/skills/minecraft-plugin-development.md) | состояние как объекты, а не флаги; изоляция арен; чек-лист валидации |

Если тема не пересекается ни с одной строкой — действовать по общим правилам ниже и по `minecraft-plugin-dev.md`.

---

## Железные правила (применять ВСЕГДА, из всех скиллов)

### Потоки
1. **Главный поток** — только он трогает `World`, `Block`, сущности, инвентари, скорборды, `WorldCreator`, `unloadWorld`, `setGameRule`, `teleport`.
2. **Async** — только файловый I/O, JDBC, HTTP, тяжёлые вычисления. В async-лямбды передаются только `Path`/`String`/`UUID`/иммутабельные данные — **никогда `Player`, `World`, `Inventory`, `ItemStack`**.
3. Возврат на главный поток — через `runTask`, `teleportAsync`-колбэк (Paper гарантирует main thread), `Menus.openOnMain`.
4. **В `onDisable` планировщик уже не принимает задачи** (`runTask` бросит `IllegalPluginAccessException`). Всё финальное — синхронно: `flusher.close()`, `database.close()`, `Menus.closeAll()`; в обработчике `InventoryCloseEvent` — ранний `if (!plugin.isEnabled()) return;` перед шедулингом.

### Жизненный цикл и утечки
5. Любую периодическую задачу хранить в поле и отменять в `onDisable` / на конце матча; задачи сами должны прекращаться при выходе из ожидаемого состояния.
6. В долгих мапах ключ — **`UUID`**, не `Player`; чистить на quit/kick/death/match-end/disable.
7. Каждый путь завершения арены/матча обязан вызывать `destroy()` (иначе `All N arena names are in use`).

### Безопасность данных
8. **Не доверять экрану**: в GUI ревалидировать права, баланс и существование листинга на каждом клике; дебаунс (`LatestOnly`).
9. **SQL только через `PreparedStatement`** с `?`; миграции — только добавлять новые шаги, никогда не править опубликованные.
10. Не шадить `sqlite-jdbc` (JNI) — только `compileOnly` + `libraries:` в `plugin.yml`.
11. Никаких `@Deprecated` API: `org.bukkit.GameRule` константы, `shouldGenerateBedrock()`, `keepSpawnLoaded(TriState)`, `Block#getBlockKey` — не использовать.

### Игровая логика
12. Значения геймплея (урон, кулдауны, награды, длительности, сообщения) — **в конфиге**, не в коде; разумные дефолты.
13. Состояние матча/игрока — **явные объекты** (фаза, роль, команда, alive/spectator), а не россыпь `boolean`.
14. Изоляция арен: чат, видимость, скорборды, лут, владение сущностями — не пересекаются между инстансами.
15. Атрибуция урона — по матрице combat-tag; урон без атрибуции игроку (огонь/падение/пустота) **не** сбрасывает и не создаёт тег.
16. Регистрация в синхроне: добавил команду/слушатель/разрешение — обнови `plugin.yml`, `onEnable`, конфиг, права в одном изменении.

---

## Чек-лист перед сдачей любой задачи

- [ ] Код компилируется на целевой API (Paper 1.21.11 / 26.3), импорты из правильного стека.
- [ ] `plugin.yml` / `paper-plugin.yml` соответствует поведению (команды, права, `libraries`).
- [ ] Ни одного обращения к Bukkit-состоянию из async; возврат на main thread есть.
- [ ] Все пути очистки: quit, kick, death, конец матча, `onDisable`.
- [ ] Нет утечек: задачи отменены, миры удалены, меню закрыты, временные сущности убраны.
- [ ] Конфиг-ключи, на которые ссылается код, существуют или имеют дефолты.
- [ ] Нет дублирования логики: детерминированное ядро вынесено из Bukkit (тестируемо JUnit).
- [ ] Прогнаны `./gradlew test` (или объяснено, почему нельзя).

---

## Индекс конспектов

| Файл | Источник |
|---|---|
| [`docs/skills/paper-disposable-world.md`](docs/skills/paper-disposable-world.md) | MrPippi/MJP-Paper-Skills → `Skills/paper/paper-disposable-world/SKILL.md` |
| [`docs/skills/paper-combat-tag.md`](docs/skills/paper-combat-tag.md) | MrPippi/MJP-Paper-Skills → `Skills/paper/paper-combat-tag/SKILL.md` |
| [`docs/skills/paper-chest-gui.md`](docs/skills/paper-chest-gui.md) | MrPippi/MJP-Paper-Skills → `Skills/paper/paper-chest-gui/SKILL.md` |
| [`docs/skills/paper-sqlite-repository.md`](docs/skills/paper-sqlite-repository.md) | MrPippi/MJP-Paper-Skills → `Skills/paper/paper-sqlite-repository/SKILL.md` |
| [`docs/skills/minecraft-plugin-dev.md`](docs/skills/minecraft-plugin-dev.md) | shixinzia/minecraft-codex-skills → `.agents/skills/minecraft-plugin-dev/SKILL.md` |
| [`docs/skills/minecraft-testing.md`](docs/skills/minecraft-testing.md) | shixinzia/minecraft-codex-skills → `.agents/skills/minecraft-testing/SKILL.md` |
| [`docs/skills/minecraft-plugin-development.md`](docs/skills/minecraft-plugin-development.md) | github/awesome-copilot → `skills/minecraft-plugin-development/SKILL.md` |
