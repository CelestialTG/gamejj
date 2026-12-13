# minecraft-testing — автотесты плагинов и модов

**Источник:** https://raw.githubusercontent.com/shixinzia/minecraft-codex-skills/main/.agents/skills/minecraft-testing/SKILL.md
**Когда смотреть:** проектирование/написание автотестов (unit, mock, gametest, CI) для Minecraft-проектов.

## Выбор стратегии

| Подход | Для чего | Нужна игра? |
|---|---|---|
| **JUnit 5** | Логика, структуры данных, NBT-сериализация | Нет |
| **MockBukkit** | События/команды/инвентарь плагина | Нет (mock-сервер) |
| **NeoForge GameTests** | Блок/сущность/мир в игре | Да |
| **Fabric GameTests** | То же | Да |
| **Integration server** | Полный жизненный цикл плагина/мода | Да |

**Правило проекта:** детерминированную логику (ядро) держать без Bukkit и покрывать JUnit; MockBukkit — только для адаптерного слоя. Для нашего стека GameTests не нужны (это про моды), но CI-схема применима.

## JUnit 5

```kotlin
testImplementation("org.junit.jupiter:junit-jupiter:5.11.0")
testRuntimeOnly("org.junit.platform:junit-platform-launcher")
tasks.test { useJUnitPlatform(); testLogging { events("passed","skipped","failed") } }
```

Тест кулдауна: инжектировать `Clock` вместо `sleep`; проверять границы и `assertThrows(IllegalArgumentException.class, …)` на негативных входах.

## MockBukkit

```kotlin
repositories { maven("https://repo.papermc.io/repository/maven-public/"); maven("https://repo.mockbukkit.org/artifactory/mockbukkit/") }
dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.0")
    testImplementation("com.github.seeseemelk:MockBukkit-v1.21:3.127.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
```

```java
@BeforeAll static void setUp() { server = MockBukkit.mock(); plugin = MockBukkit.load(MyPlugin.class); }
@AfterAll  static void tearDown() { MockBukkit.unmock(); }
```

Паттерны:
- **Событие**: `player.simulateJoin()` → `player.assertSaid("Welcome, Steve!")`; `BlockBreakEvent` → `server.getPluginManager().callEvent(event)` → `assertTrue(event.isCancelled())`.
- **Команда**: `server.dispatchCommand(player, "myplugin info")` → `assertTrue(result)` + `assertSaid(...)`; права через `player.setOp(false)`.
- **Инвентарь**: `player.getInventory().contains(Material.STONE_SWORD)` / `contains(Material.BREAD, 16)`.
- **Планировщик**: `server.getScheduler().performTicks(40L)` → проверка побочного эффекта.
- **PDC**: собрать `EntityDeathEvent` с `setKiller` → `callEvent` → `getOrDefault(key, INTEGER, 0) == 1`.

## GameTests (моды — для справки)

- NeoForge: `@GameTestHolder(MOD_ID)`, `@PrefixGameTestTemplate(false)`, `@GameTest(template="mymod:empty", timeoutTicks=200)`; `helper.setBlock`, `helper.runAfterDelay(ticks, …)`, `helper.succeed()` **обязателен** в конце; `spawnWithNoFreeWill`.
- Пустая структура `.nbt` в `src/main/resources/data/mymod/structures/empty.nbt`, генерится `/test create mymod:empty 3 3 3`, коммитить в VCS.
- Запуск: `./gradlew runGameTestServer`, `/test runall`.
- Fabric: `implements FabricGameTest`, entrypoint `fabric-gametest` в `fabric.mod.json`.
- Ассерты `GameTestHelper`: `assertBlock/BlockState/BlockPresent/BlockNotPresent`, `assertEntityPresent(pos,radius)/NotPresent/Count/Property`, `assertContainerContains/Empty`, `succeed/fail`, `runAfterDelay/onEachTick/succeedWhen/succeedOnTickWhen`.

## CI (GitHub Actions)

```yaml
jobs:
  unit-tests:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { java-version: '21', distribution: 'temurin' }
      - uses: gradle/actions/setup-gradle@v3
      - run: ./gradlew test
```

Ссылки: MockBukkit (GitHub + readthedocs), NeoForge GameTest docs, Fabric GameTest wiki, JUnit 5 guide.
