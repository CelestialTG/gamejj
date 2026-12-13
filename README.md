# gamejj

**CUSTOMTAB** — модульный Paper-плагин для полной настройки клиентских интерфейсов Minecraft:
TAB-лист, префиксы и группы, header/footer, Scoreboard, BossBar, Nametags, анимации и собственный
Image Engine (PNG/GIF → bitmap font → ресурспак).

> Проект в разработке. Текущий статус — **Этап 1 (Core TAB)**: модульная система, атомарный
> конфиг с откатом, TAB header/footer с groups, шаблоны и плейсхолдеры, live reload,
> команда `/customtab`, тесты и CI.

## Документация

| Документ | Содержание |
|---|---|
| [docs/CUSTOMTAB-stages.md](docs/CUSTOMTAB-stages.md) | Этапы разработки, задачи, критерии готовности |
| [docs/CUSTOMTAB-feasibility.md](docs/CUSTOMTAB-feasibility.md) | Оценка реализуемости, ограничения клиента, риски |
| [docs/CUSTOMTAB-decisions.md](docs/CUSTOMTAB-decisions.md) | Журнал технических решений и открытые вопросы |
| [docs/CUSTOMTAB-report-stage1.md](docs/CUSTOMTAB-report-stage1.md) | Отчёт по этапу 1 (Core TAB) |
| [AGENTS.md](AGENTS.md) | Конвенции проекта и навигатор по техническим скиллам |
| [docs/skills/](docs/skills/) | Конспекты скиллов: Paper, GUI, SQLite, тесты, архитектура |

## Сборка

Требования: JDK 21. Локально:

```bash
gradle build            # сборка + тесты, jar в build/libs/
gradle test             # только тесты
```

CI собирает каждый пуш (GitHub Actions, workflow `Build`), jar доступен в артефактах запуска.

## Установка (dev)

1. Скачать `CustomTAB-<version>.jar` из артефактов CI или собрать локально.
2. Положить в `plugins/` сервера Paper 1.21.11.
3. Запустить сервер, проверить `/customtab info` и `/customtab diagnose`.

## Команды

| Команда | Права | Назначение |
|---|---|---|
| `/customtab info` | `customtab.admin` | Версия, модули, сервер |
| `/customtab modules` | `customtab.admin` | Состояние модулей |
| `/customtab reload` | `customtab.reload` | Перезагрузка конфига с откатом |
| `/customtab validate` | `customtab.admin` | Проверка конфига без применения |
| `/customtab diagnose` | `customtab.diagnose` | Диагностика |
| `/customtab performance` | `customtab.performance` | Базовые метрики |
| `/customtab preview` | `customtab.preview` | Предпросмотр header/footer без рассылки |
| `/customtab image list|build <name> [width]` | `customtab.images` | Библиотека изображений и сборка глифов |
| `/customtab pack build\|status` | `customtab.pack` | Сборка и состояние ресурспака |
| `/customtab pack list\|use <n>` | `customtab.pack` | История версий пака и откат |
| `/customtab pack send [ник\|all]` | `customtab.pack` | Отправить текущий пак игроку или всем |
| `/customtab anim list|reload` | `customtab.admin` | Анимации: список с текущим кадром, перезагрузка |
| `/customtab preset list|apply <name>|restore [backup]` | `customtab.presets` | Готовые раскладки TAB с откатом |

## Анимации

Файл `plugins/CustomTAB/animations/animations.yml`. В шаблонах header/footer доступны три
равнозначные формы: `%anim:moon%`, `%anim_moon%`, `<anim:moon>`.

Id анимации — это имя секции в файле: буквы, цифры, `_` и `-` между ними (`server-name`, `moon`,
`sky_wars-2`). Любой другой id отвергается при загрузке, потому что до него нельзя было бы
добраться из шаблона; `enabled` зарезервирован.

```yaml
moon:
  type: FRAMES          # FRAMES | TYPEWRITER | GRADIENT | PULSE
  interval: 4           # тиков между кадрами: 4 = 5 кадров/с
  frames: ["<gray>◐</gray>", "<gray>◑</gray>"]

server-name:
  type: GRADIENT
  interval: 2
  text: "MOON NETWORK"
  colors: ["#55AAFF", "#AA55FF"]
```

Кадры FRAMES — это разметка, теги сохраняются. TYPEWRITER и PULSE считают текст простым и
экранируют его. Кадры вычисляются по серверному тику и кешируются один раз на кадр, поэтому
нагрузка не зависит от числа игроков. При загрузке в лог попадает реальная стоимость
(«4 defined, 24 updates/s in total»), а отдельная анимация дороже 10 кадров/с помечается
предупреждением с подсказкой поднять `interval`.

