# paper-combat-tag — PvP-тег боя

**Источник:** https://raw.githubusercontent.com/MrPippi/MJP-Paper-Skills/main/Skills/paper/paper-combat-tag/SKILL.md
**Когда смотреть:** после боя игрок «в бою» N секунд: нельзя команды/плагинные телепорты, выход = смерть; надо правильно определить **кто кому нанёс урон**.

## Архитектура: два слоя

- **core** (`CombatTagService`, `CommandPolicy`, `KickRule`, `TeleportRule`, `ActionLedger`) — только `UUID`, `long` (мс), строки. **Не импортирует `org.bukkit`** → тестируется чистым JUnit, без MockBukkit.
- **adapter** — слушатели переводят Bukkit-события во входы ядра и вердикты ядра в отмены/сообщения/экзекуции.
- Публичный `CombatTagApi` — через `ServicesManager` (см. paper-service-api: `softdepend`, не кэшировать, **не релоцировать пакет api**).

## Требования версии

- Paper 1.21.11 / 26.3: `DamageSource`, `PlayerKickEvent.Cause`, `PotionEffectType#getEffectCategory()` (старый `PotionEffectTypeCategory` deprecated for removal в 26.3).
- Spigot: ядро переносимо; заменить Adventure-сообщения и `PlayerKickEvent.Cause`.

## Параметры

`base_package`, `duration_seconds` (20, сбрасывается при каждом ударе нанесённом/полученном), `command_whitelist` (`msg`, `r`, `tell` — **канонические имена**, алиасы нормализуются), `logout_mode` (`KILL` / `DROP_ITEMS`), `blocked_teleport_causes` (`COMMAND`, `PLUGIN`; pearl/chorus/порталы по умолчанию разрешены), `bypass_permission` (`combattag.bypass` — не тегируются).

## Матрица атрибуции урона (главное)

| Источник | Как определить | Примечание |
|---|---|---|
| Ближний бой | `DamageSource#getCausingEntity()` — `Player` | Базовый случай |
| Стрелы, трезубцы, снежки, удочки | `Projectile#getShooter()` — `Player` | `getCausingEntity` обычно уже стрелок; fallback `getDirectEntity` |
| Зелья splash/lingering | `PotionSplashEvent`: `ThrownPotion#getShooter()` + вредный эффект + `intensity > 0` | Яд/иссушение не наносят число → `EntityDamageEvent` не летит |
| Облака зелий | `AreaEffectCloudApplyEvent`: `AreaEffectCloud#getSource()` | Остаток lingering-зелья |
| TNT | `TNTPrimed#getSource()` (поджигатель) | Цепные детонации сохраняют поджигателя |
| Кристаллы Энда | Записать, **кто ударил кристалл**; при взрыве найти за короткое окно | У кристалла нет поля «кто ударил» |
| Якоря возрождения / кровати | Записать правый клик (`ActionLedger`); на `BLOCK_EXPLOSION` искать по `getDamageLocation()` | Клик и взрыв в одном тике, окно 1–2 тика |
| Прирученные волки | `Tameable#getOwnerUniqueId()` (только если хозяин онлайн) | |
| Огонь/падение/пустота после удара | **НЕ сбрасывать тег** и не создавать новый | Иначе горение продлевает бой бесконечно; для смерти — `lastAttacker` |
| Самоповреждение, отменённые события | Игнорировать | `MONITOR` + `ignoreCancelled = true` |

## Компоненты

Core: `CombatTagService`, `ActionLedger`, `CommandPolicy`, `KickRule`, `TeleportRule`.
Config: `CombatConfig` (immutable record), `config.yml`.
Adapter: `AttackerResolver`, `CombatTagger`, `DamageListener`, `PotionListener`, `BombListener`, `CommandListener`, `TeleportListener`, `KickListener`, `QuitListener`, `DeathListener`, `CombatTicker`, `CombatMessages` (MiniMessage).
API: `CombatTagApi` (пакет `.api`), `CombatTagApiImpl`.

## Потоки

- Ядро и все слушатели — **только main thread**, без локов; из async данные брать снапшотом на main.
- `CombatTicker` — **один** `runTaskTimer` на сервер (не таймер на игрока), раз в секунду.
- `onDisable`: отменить задачи, `clear()`; API при необходимости других потоков читает иммутабельный снапшот.

## Ловушки

- Попал под взрыв/зелье, но не в теге → у урона нет causing entity: смотреть матрицу (кристаллы/якоря/кровати — `ActionLedger`, зелья — `PotionSplashEvent`).
- Кика и не наказало → судить по `PlayerQuitEvent#getReason()` нельзя; использовать вайтлист `PlayerKickEvent.Cause` (второй клиент = способ побега).
- Алиасы/`namespace:cmd` обходят вайтлист → резолвить каноническое имя через `CommandMap#getCommand`.
- Жемчуг тоже заблокирован → блокировать только `COMMAND` и `PLUGIN`.
- Горение не даёт тегу закончиться → не сбрасывать тег от урона без атрибуции игроку.
- Стек-трейс каждую секунду → исключение в таймере: `try/catch` вокруг `run()`, лог только первого.
- Смерть отменена, а тег очищен → слушатель без `ignoreCancelled`.
- Другие плагины не видят API → пакет api релоцирован / `load` слишком рано (`softdepend`, без кэширования).
