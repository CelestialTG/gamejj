# minecraft-plugin-dev — базовый каркас Paper-плагина (1.21.x)

**Источник:** https://raw.githubusercontent.com/shixinzia/minecraft-codex-skills/main/.agents/skills/minecraft-plugin-dev/SKILL.md
**Когда смотреть:** настройка проекта, `plugin.yml`, команды, слушатели, планировщики, PDC, Adventure, конфиг, Vault, build.

## Границы

- **Когда:** серверный плагин Paper/Bukkit/Spigot на JavaPlugin API.
- **Не когда:** клиентские моды/лоадеры (Forge/NeoForge/Fabric); чистые датапаки/команды.

## Платформы

Paper (рекомендуется: все Bukkit+Spigot API + async chunks + нативный Adventure) → Spigot (легаси) → Bukkit (не для нового) → Folia (регион-потоки, особые шедулеры).

## Сборка (Gradle Kotlin DSL)

```kotlin
plugins { java; id("com.gradleup.shadow") version "8.3.0" }
group = "com.example"; version = "1.0.0-SNAPSHOT"
repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://jitpack.io") // Vault
}
dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
    compileOnly("com.github.MilkBowl:VaultAPI:1.7") // опционально
}
java { toolchain.languageVersion.set(JavaLanguageVersion.of(21)) }
tasks {
    processResources { filesMatching("plugin.yml") { expand("version" to project.version) } }
    shadowJar { archiveClassifier.set("") }
    build { dependsOn(shadowJar) }
}
```

Gradle 8.8; wrapper `gradle-8.8-bin.zip`.

## plugin.yml

```yaml
name: MyPlugin
version: "${version}"
main: com.example.myplugin.MyPlugin
api-version: '1.21'          # НЕ '1.21.11' — шире совместимость; точная версия — только при необходимости
commands:
  myplugin: { description: …, usage: /myplugin <subcommand>, permission: myplugin.use, aliases: [mp] }
permissions:
  myplugin.use: { description: …, default: true }
  myplugin.admin: { description: …, default: op }
```

## Каркас

- `JavaPlugin`: `saveDefaultConfig()` → `registerEvents` → `getCommand("x").setExecutor/setTabCompleter` → лог.
- Слушатели: `@EventHandler(priority, ignoreCancelled)`; порядок `LOWEST→LOW→NORMAL→HIGH→HIGHEST→MONITOR`; `MONITOR` — только логирование (не менять исход); `ignoreCancelled = true` по умолчанию.
- Команды: `CommandExecutor + TabCompleter`; проверять `instanceof Player` перед кастом; switch по подкомандам; `getDescription().getVersion()` для info; tab — фильтр по префиксу.
- Планировщики: `runTaskLater` (main, через 20 тиков = 1 с), `runTaskTimer` (main, период), `runTaskAsynchronously` (I/O; **Bukkit API нельзя** — вернуться через `runTask`), `BukkitRunnable` с `cancel()`.
- PDC: `NamespacedKey` создавать один раз (в классе плагина); `getPersistentDataContainer().set/getOrDefault/has/remove` с `PersistentDataType`; работает на игроках, сущностях, предметах, чанках; на `ItemStack` через `getItemMeta().getPersistentDataContainer()`.
- Adventure: `Component.text(..., NamedTextColor.X, TextDecoration.BOLD)`, `clickEvent(runCommand)`, `hoverEvent(showText)`, MiniMessage (`<gradient:red:yellow>`), `showTitle(Title.title(..., Times.times(...)))`, `sendActionBar`. Легаси `§`-цвета не смешивать.
- Конфиг: `getConfig().getInt/String/Boolean(path, default)`, `saveDefaultConfig`, `reloadConfig`, `saveConfig`; кастомный YAML — `saveResource` + `YamlConfiguration.loadConfiguration(file)`.
- Vault: `getServicesManager().getRegistration(Economy.class)` → provider; `softdepend`, `has/withdrawPlayer`.
- Paper-специфика: `world.getChunkAtAsync(x,z).thenAccept(...)` (колбэк на main), `meta.setCustomModelData`, `Bukkit.createProfile(uuid).update().thenAccept(...)` (async профиль), проверка `getPlugin("WorldGuard") != null` перед интеграцией.

## Чек-листы

- Новый слушатель: implements `Listener` → `@EventHandler` → `registerEvents` в `onEnable` → `ignoreCancelled`.
- Новая команда: `plugin.yml` → executor (+tab) → регистрация.
- Данные: простое — config; на сущность — PDC; большое — async + файл/БД.
- Задача: main или async? → хранить `BukkitTask` → отменять в `onDisable` (или `cancelTasks(plugin)`).

## Сборка/валидация

`./gradlew shadowJar` → `build/libs/my-plugin-1.0.0-SNAPSHOT.jar` → `plugins/`; `run-task` плагин для `runServer`.
Валидатор из скилла: `.agents/skills/minecraft-plugin-dev/scripts/validate-plugin-layout.sh --root . [--strict]` — проверяет ключи `plugin.yml` (name/version/main/api-version), что main-класс существует и extends `JavaPlugin`, и антипаттерн `/reload`.

Ссылки: Paper Javadoc 1.21, docs.papermc.io, docs.advntr.dev, VaultAPI, jpenilla/run-task.
