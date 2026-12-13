# paper-disposable-world — одноразовые миры и сбрасываемые арены

**Источник:** https://raw.githubusercontent.com/MrPippi/MJP-Paper-Skills/main/Skills/paper/paper-disposable-world/SKILL.md
**Когда смотреть:** мини-игры, дуэли, данжи, где мир «создал → сыграл → удалил» или арену надо вернуть в исходное состояние после матча.

## Два маршрута

| | World swapping (копия + unload + delete) | In-place reset (запись + восстановление) |
|---|---|---|
| Для чего | Большие разрушения, важные инвентари сундуков, большие арены | Маленькие арены, ограниченные разрушения, быстрые серии матчей |
| Стоимость матча | Копия папки (скрывается предгенерацией пула) | Пропорциональна числу изменённых клеток |
| Полнота | Полная (включая содержимое контейнеров и сущностей) | Только `BlockData`; содержимое сундуков/табличек — отдельно |
| Риск | Место на диске, file lock на Windows | Незаписанные источники изменений → overflow → падение на swap |

Можно комбинировать: обычно in-place, при `overflowed` — снести мир и взять свежий из пула.

## Три главные тихие ошибки (шаблон их защищает)

1. `createWorld` **молча грузит уже существующие данные** (упавшая арена) или генерирует террейн поверх неполной папки. → Перед созданием проверять реальную папку данных (на 26.x: `<main world>/dimensions/minecraft/<name>`, не рядом с главным миром); `requireFresh` + `purgeStaleAsync` на старте.
2. Крэш посреди копирования/удаления оставляет полупапку под настоящим именем мира. → Копировать в `<name>.copying` и **атомарно переименовывать**; перед удалением переименовать в `<name>.deleting`; на старте чистить суффиксный мусор.
3. Выгрузка мира с игроками внутри. → Сначала `teleportAsync` игроков, подтвердить `getPlayers().isEmpty()`, только потом `unloadWorld`. Никогда не выгружать `getWorlds().get(0)`.

## Требования версии / деприкейты

- Paper 1.21.11 / 26.3, чистый Paper API.
- GameRule: старые константы `org.bukkit.GameRule` (`DO_DAYLIGHT_CYCLE`…) `@Deprecated` в обеих версиях; ваниль перешла на snake_case ключи (`advance_time`, `spawn_mobs`…). Использовать `Registry.GAME_RULE.get(NamespacedKey.minecraft(key))` — одинаково в обеих версиях; ненайденный ключ только логируется.
- Не использовать: `ChunkGenerator#shouldGenerateBedrock()` (нет эффекта с 1.19.2), `WorldCreator#keepSpawnLoaded(TriState)` (нет эффекта с 1.21.9), `Block#getBlockKey` (кодирует только y −512..511) — `ChangeRecorder` пакует свои ключи.
- Хранилище 26.x (проверено на живой 26.3): каждый мир из `WorldCreator` — **измерение главного мира**, `<main world>/dimensions/minecraft/<name>/`, без своего `level.dat`, UUID в `data/paper/metadata.dat`. 1.21.11 — `<world container>/<name>/` с `level.dat` + `uid.dat`. Пути строить через `WorldFolders.dataRoot` / `World#getWorldPath()`. **Шаблоны не переносимы между раскладками.**
- Spigot: не подходит (нужен `teleportAsync` и раскладка Paper).

## Компоненты шаблона

| Класс | Роль |
|---|---|
| `VoidChunkGenerator` | Генератор пустоты |
| `ArenaNames` | Серийные имена `arena_1…`, переиспользует номера |
| `ArenaRules` | Difficulty + GameRule по registry-ключам сразу после создания |
| `WorldFolders` | Папка данных по версии, копия шаблона (SKIP: `session.lock`, UUID-файл: 26.x `data/paper/metadata.dat`, 1.21.11 `uid.dat`), атомарный rename, удаление через rename |
| `DisposableWorlds` | create / copy / unload / destroy |
| `ArenaPool` | Пул предсозданных простаивающих миров |
| `ChangeRecorder` | Карта baseline: изменённый блок → исходный `BlockData` |
| `DebrisSweeper` | Чистка дропа, стрел, TNT-вагонеток (сущности — не блоки!) |
| `ArenaResetService` | Батч-восстановление в бюджет на тик, затем sweep |
| `ArenaPlugin` | Сборка, лимиты (pool size, бюджет на тик) |

Параметры: `base_package`, `name_prefix` (`arena_` — **зарезервирован, не путать с реальными мирами**), `template_folder` (копия `World#getWorldPath()` арены, снятая на **той же** версии MC, содержит `region/`), `pool_size`, `reset_mode` (`swap`/`in-place`), `blocks_per_tick` / `nanos_per_tick` (≈2000 / 2 мс).

## Потоки

| Операция | Поток |
|---|---|
| `createWorld`, `unloadWorld`, `setGameRule`, `teleportAsync` | **main** |
| `getBlockAt`, `setBlockData`, `getEntitiesByClasses`, `remove` | **main** |
| События `ChangeRecorder` и `drain` | main (без локов) |
| `WorldFolders.copyTemplate` / `deleteWorld` | **async** (blocking IO); исключение — `closeAllSync` на shutdown |
| Колбэк `teleportAsync` | main, но мир всё равно перепроверять |

Async-лямбды носят только `Path`/`String`. На `onDisable` — `closeAllSync()`, не `runTask`.

## Подводные камни (fallback-таблица, сжато)

- Мир пустой / блоки прошлого матча → `createWorld` поверх неполной папки или старые данные; проверять `dataRoot`, чистить на старте.
- Мусорная папка загрузилась как мир → копировать в `.copying`, удалять через `.deleting`.
- Два мира с одним UUID / `session.lock` → скопирован UUID-файл или `session.lock`; SKIP-сет.
- Старые арены не чистятся на 26.x → код строил пути от `getWorldContainer()`; использовать `dataRoot`.
- Легаси-папка в корне исчезает на 26.x → Paper импортирует её в `dimensions/` и удаляет оригинал; шаблоны делать только с 26.x.
- Террейн стал ванильным → генератор не сохранён в мире; передавать `generator(...)` при каждой загрузке.
- `unloadWorld` false → в мире игроки / это дефолтный мир.
- `AccessDeniedException` на Windows → файлы только что выгружены, ретрай через несколько секунд; `purgeStaleAsync` добивает.
- `All N arena names are in use` → утечка миров, каждый путь обязан звать `destroy`.
- GameRule не применился → ключ переименован; сверять через `Registry.GAME_RULE`.
- После restore пропущены блоки → командные блоки/другие плагины не шлют события → перевести арену на swap или доп. скан региона.
- Пустые сундуки после restore → baseline хранит только `BlockData`; нужен swap или снапшот `TileState`.
- Лаги при restore → снизить бюджет; для сотен тысяч клеток — NMS-путь (`nms-chunk-access`: писать `LevelChunkSection` напрямую, потом один пересчёт света). NMS — только когда реально нужно, не заранее.
