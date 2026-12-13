# paper-chest-gui — меню-сундуки без дюпа

**Источник:** https://raw.githubusercontent.com/MrPippi/MJP-Paper-Skills/main/Skills/paper/paper-chest-gui/SKILL.md
**Когда смотреть:** магазин, список, страница подтверждения, настройки — любое chest-inventory меню на чистом Bukkit/Paper API (без NMS).

## Суть — не «как показать», а «как не дать утащить/задюпать»

1. Один `InventoryHolder` на вид меню, все делят **одну marker-интерфейс** → на весь плагин **один `GuiListener`**, решающий «это моё меню?».
2. Всегда отменять клики и драг по верхнему меню; **и на нижнем инвентаре** — shift-клик, цифровые клавиши, двойной клик, свап в offhand. Иначе предметы въезжают в меню и выезжают из него.
3. **Ревалидация каждого клика**: права, баланс, существует ли листинг — никогда не верить нарисованному на экране.
4. После async-работы вернуться на main и проверить, что меню **всё ещё открыто**, прежде чем обновлять.
5. В `onDisable` закрыть все меню (иначе «призрачные предметы»); в `InventoryCloseEvent` — `if (!plugin.isEnabled()) return;` перед шедулингом.

Смежное: ввод текста/чисел и да/нет — `paper-dialog-ui`; кастомная логика контейнера/спецслоты — `nms-custom-menu`.

## Требования версии

- Paper 1.21.11 / 26.3, один шаблон на обе (`InventoryView` с 26.2 — интерфейс; шаблон использует только `event.getInventory()` и `player.getOpenInventory()`).
- Spigot: ядро переносимо (holder + guard — Bukkit API); заменить Adventure, `ItemStack#editMeta`, data component `TOOLTIP_DISPLAY`.

## Параметры

`package`, `menu_kinds`, `rows` (6 = 54 слота: верхние 45 контент, нижний ряд — навигация), `icons_file` (`gui.yml`: Material + MiniMessage имя/лор), `permission` (перепроверяется на каждый клик).

## Компоненты

`ShopMenu` (marker `InventoryHolder` + `onClick`/`onClose`), `MenuClick` (immutable снапшот клика), `NavSlot` (фикс. слоты), `Icons` (груз из `gui.yml` + отключение курсива глобально), `PlayerItems` (`giveOrDrop` при полном инвентаре), `LatestOnly` (тикеты «побеждает последний клик»), `PagedListMenu`, `Menus` (open/close, async→main, `updateIfStillOpen`, `closeAll`), `GuiListener` (единственный слушатель кликов/драга/закрытия/quit), `ShopPlugin`.

`gui.yml`: `titles.list` — `"<dark_gray>Shop <gray>(<page>/<pages>)"`; `icons.prev/next/page/entry/confirm/cancel`. Весь видимый текст — в `gui.yml` (MiniMessage), в коде литералов нет (кроме защитных, которым место в `lang.yml`). Выбранная/невыбранная строка — общие префиксы (`" <white>▸ "` / `"   <gray>"`). Пустые слоты оставлять пустыми; «мёртвый слот» — `setHideTooltip(true)`.

## Потоки

- События/`onClick`/создание инвентаря/`openInventory` — main; JDBC/HTTP — async.
- В async-лямбдах только `UUID` и immutable (`List.copyOf`), никаких `Player`/`Inventory`/`ItemStack`.
- `Menus.openOnMain` / `updateIfStillOpen` включают три проверки: плагин включён → игрок онлайн → меню открыто.
- Быстрые клики: синхронная перерисовка по текущему состоянию; async-загрузки — через `LatestOnly`.
- Открыть другое меню / закрыть изнутри `InventoryClickEvent` — `openNextTick` / `closeNextTick`.
- `closeAll()` в `onDisable` синхронно дёргает `onClose` → шедулинг там бросит `IllegalPluginAccessException`; синхронная уборка (вернуть предметы) выполняться должна.

## Ловушки

- Забирают иконки → отменяли только верхние клики, забыли shift/цифры/двойной клик → полный `GuiListener`.
- Драг в меню → не обработан `InventoryDragEvent`; отменять драг с `rawSlot < topSize`.
- Купил без списания / списало дважды → доверие экрану или даблклик; ревалидация + дебаунс, не выдавать предмет при неудачной оплате.
- Старый async-ответ перезаписал новый экран → тикеты `LatestOnly`.
- NPE / не то меню после async → `updateIfStillOpen`.
- `IllegalPluginAccessException` при выключении → проверка `plugin.isEnabled()` перед шедулингом.
- Лишние/пропавшие предметы после рестарта → `onDisable` не закрыл меню; `closeAll` + возврат предметов в `onClose`.
- Предметы пропадают при полном инвентаре → игнорировался возврат `addItem`; `PlayerItems.giveOrDrop`.
- Курсор/предметы ломаются при открытии меню прямо в клике → `openNextTick`.
- Иконки курсивом → Bukkit курсивит кастомные имена; `Icons` выключает курсив глобально.
