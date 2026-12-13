# paper-sqlite-repository — SQLite-персистентность

**Источник:** https://raw.githubusercontent.com/MrPippi/MJP-Paper-Skills/main/Skills/paper/paper-sqlite-repository/SKILL.md
**Когда смотреть:** статистика, профили, дома/точки, рейтинг, любые данные, которые должны переживать рестарт. Пример домена в скилле — «дом игрока».

## Четыре принципа

1. **Одно соединение, один поток-писатель.** SQLite пишет только один писатель за раз → не пул соединений, а одно соединение с WAL + `busy_timeout`.
2. **Версионные миграции.** `PRAGMA user_version` = число применённых шагов; шаги только **дописываются**, опубликованные никогда не переупорядочивать и не менять. Каждый шаг — одна транзакция (при падении откат, БД на последней целой версии). База новее кода → отказ стартовать (защита от даунгрейда и потери данных).
3. **Repository без Bukkit.** Домен — только JDK-типы, реализация — только `PreparedStatement` → юнит-тесты на `jdbc:sqlite::memory:` без MockBukkit.
4. **write-behind.** Main thread только меняет память и помечает dirty; один поток пишет батчами. В `onDisable` шедулер уже мёртв → **финальный flush синхронный**.

## Требования

- Paper 1.21.11 / 26.3 (только Bukkit scheduler + JDBC), Paperweight не нужен.
- `org.xerial:sqlite-jdbc` содержит JNI: **не шадить и не релоцировать**; грузить через `libraries:` в `plugin.yml` (`paper-plugin.yml` — `libraries` не поддерживает, там `PluginLoader`).
- Spigot: ядро переносимо; заменить Adventure-сообщения.

## Сборка

```groovy
compileOnly 'io.papermc.paper:paper-api:26.3.build.273-stable'
compileOnly 'org.xerial:sqlite-jdbc:3.49.1.0'
testImplementation 'org.xerial:sqlite-jdbc:3.49.1.0'
testImplementation platform('org.junit:junit-bom:5.11.4')
testImplementation 'org.junit.jupiter:junit-jupiter'
testRuntimeOnly 'org.junit.platform:junit-platform-launcher'
```

```yaml
# plugin.yml
name: Homes
main: com.example.homes.HomesPlugin
api-version: '26.3'
libraries:
  - org.xerial:sqlite-jdbc:3.49.1.0
```

## Компоненты и ключевые решения

| Класс | Что важно |
|---|---|
| `DataAccessException` | Unchecked: ловится и в `onEnable`, и в async-задачах |
| `SqliteDatabase` | `open()`: mkdirs, `Class.forName("org.sqlite.JDBC")`, pragmas `journal_mode=WAL`, `busy_timeout=3000`, `foreign_keys=ON` (по умолчанию OFF и **на соединение**). `connection()` — всегда через него (поздняя задача после `close()` получит внятную ошибку); `close()` безопасен для «не открыта/уже закрыта»; `inMemory()` для тестов (у каждого соединения своя БД!) |
| `SchemaMigrations` | `Step(sql...)`, `run()` сверху вниз от `user_version`, отказ если `current > steps.size()`; `apply()`: autoCommit off → шаги + `PRAGMA user_version = N+1` → commit; `rollback` при ошибке в try/finally с восстановлением autoCommit. `PRAGMA` не биндится — только свой int |
| `HomeSchema` | `List.of(Step(V1 CREATE TABLE homes(owner,name PRIMARY KEY(owner,name), world,x,y,z,yaw,pitch)), …)` — только append |
| `Home` (record) | Только JDK; валидация в компактном конструкторе (имя не blank) |
| `HomeRepository` | `findByOwner`, `find`, `save` (upsert), `delete` (bool). Реализации обязаны быть thread-safe; main thread не зовёт (диск IO) |
| `SqliteHomeRepository` | Все методы `synchronized` (общее одно соединение: писатель + async-чтения), только `PreparedStatement` + try-with-resources, upsert `ON CONFLICT (owner,name) DO UPDATE SET … = excluded.…`, `saveAll` в одной транзакции |
| `HomeFlusher` | dirty-map `ConcurrentHashMap<Key(owner,name), Optional<Home>>` — «последнее намерение» (`of` = записать, `empty` = удалить). Single-thread executor (daemon `Homes-writer`). `requestFlush()` → `execute(drain)`; `RejectedExecutionException` после shutdown — debug (финальный flush покроет). `drain()`: `Map.copyOf(dirty)` + `dirty.remove(key, value)` → апдейт, пришедший во время записи, не затирается; ошибка сохраняется в dirty и ретраится. `close()`: shutdown → awaitTermination(timeout) → shutdownNow при таймауте → **синхронный drain на вызывающем потоке** → лог оставшихся |
| `HomeService` | Чтение: `runTaskAsynchronously` → при ошибке пустой список + лог → `runTask` (main) → callback. Запись: `flusher.markSaved/markDeleted`, вызывающий никогда не блокируется на диске |
| `HomesPlugin` | `onEnable`: repo.initialize() (в catch — `disablePlugin`); периодический `runTaskTimerAsynchronously(flusher::requestFlush, 100, 100)` (шедулер лишь «будит» писателя). `onDisable`: `flusher.close(10)` → `database.close()` — именно в таком порядке |

Структура: `domain/` (Home, HomeRepository — без Bukkit), `persistence/` (Database, Migrations, Schema, Repository, Flusher), тест в `src/test/java/.../persistence/`.

## Ловушки

- `No suitable driver` / `ClassNotFoundException: org.sqlite.JDBC` → нет `libraries:` или используется `paper-plugin.yml`.
- `UnsatisfiedLinkError` → sqlite-jdbc зашэйжен/релоцирован. Только `compileOnly` + `libraries:`.
- `SQLITE_BUSY: database is locked` → несколько соединений пишут или короткий `busy_timeout`. Одно соединение + один писатель.
- FK не работают → `foreign_keys=ON` выполнять в `open()` **каждый раз** (на соединение).
- Миграция упала посреди → без транзакции. Шаг = транзакция, `user_version` внутри неё.
- После апгрейда старые данные кривые → правили опубликованный шаг. Только новые шаги.
- Потеря последних секунд при shutdown → шедулинг в `onDisable`; `close()` сперва синхронно дрейнит, потом `database.close()`.
- `Database is closed` после shutdown → поздняя async-задача; всегда `database.connection()`, `DataAccessException` ловить и логировать в задаче.
- Тестам нужен сервер → Bukkit-типы протекли в домен; только JDK + `jdbc:sqlite::memory:`.
