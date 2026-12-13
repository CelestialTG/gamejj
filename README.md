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
