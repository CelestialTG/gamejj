# Диагностика ресурс-пака

Как понять, почему логотип в TAB не появился. Идти сверху вниз: каждая ступень отвечает на один
вопрос, и первая же «нет» — это и есть причина.

## 1. Есть ли картинка

```
/customtab image list
```

Файлы лежат в `plugins/CUSTOMTAB/images/`. Поддерживаются `png` и `gif`; имя файла без расширения
становится именем картинки (`logo.png` → `<image:logo>`).

Ошибки импорта читаются буквально, все они называют путь и лимит:

| Сообщение | Причина |
| --- | --- |
| `unsupported image type '.jpg'` | формат не поддержан — пересохраните в PNG |
| `is N bytes, budget is M` | файл больше `resource-pack.assets.max-source-bytes` |
| `is WxH, budget side is N` | сторона больше `max-source-size`; проверяется **по заголовку**, до декодирования |
| `would need N px per glyph row after scaling` | высота после `target-scale` больше `max-glyph-height` |
| `needs N glyphs, per-image limit is M` | картинка слишком широкая для `max-glyphs-per-image` |

## 2. Собрался ли пак

```
/customtab pack build
/customtab pack status
```

`status` печатает текущую версию строкой вида
`v7, 154321 B, sha1 abcdef12…, pack-7.zip`. Если последней строкой идёт `last error`, сборка
упала — текст ошибки совпадает с таблицей выше плюс две особые ситуации:

- `no images found` — папка `images/` пуста;
- `duplicate image name 'logo'` — лежат и `logo.png`, и `logo.gif`.

## 3. История версий и откат

```
/customtab pack list
/customtab pack use 6
```

Каждая сборка публикуется как `resourcepack/versions/pack-<n>.zip`. Хранятся последние
`PackVersions.DEFAULT_KEEP` (5) штук **плюс** та, что выбрана сейчас, — поэтому откат никогда не
удаляет файл, который сервер раздаёт. Обрезка выполняется при публикации и при старте, так что
сервер, который перестал пересобирать пак, не копит файлы вечно.

## 4. Настроена ли доставка

```
/customtab pack status
```

Строка `hosting:` говорит, откуда клиент возьмёт файл.

- **external** — `resource-pack.external.url`. Плагин делает фоновую HEAD-проверку (8 секунд) и
  печатает `external host: OK (HTTP 200)` либо причину. Если размер на хосте не совпадает с
  локальной сборкой, выводится `Stale pack: the file on the host is N B, the local build is M B` —
  это самая частая причина «пак есть, а картинок нет»: клиент скачал старый файл.
- **builtin** — плагин раздаёт файл сам, но ему нужен публичный адрес
  (`resource-pack.builtin.public-url`). Пока адреса нет, `pack send` честно скажет, чего не хватает,
  вместо тихого бездействия.

## 5. Дошёл ли пак до игрока

```
/customtab pack send <ник>
/customtab pack send all
```

Статусы (`PackDelivery.Status`):

| Статус | Что значит |
| --- | --- |
| `NOT_SENT` | отправки не было; при `sendOnJoin: false` это норма |
| `SENT` | пак отправлен, ответа клиента ещё нет |
| `ACCEPTED` | клиент применил пак — глифы должны быть видны |
| `DECLINED` | игрок отказался: TAB остаётся рабочим, картинки показываются текстовым fallback |
| `FAILED` | клиент не смог применить пак (битый ZIP, недоступный URL) |

Событие клиента о чужом паке игнорируется: на сервере с несколькими паками статус не перепутается.

## 6. Пак принят, а картинки нет

1. `sha1` в `pack status` и SHA-1 на хосте должны совпадать — иначе клиент закэшировал старую версию.
   Лечится новым номером версии (он в URL), а не правкой файла на месте.
2. Проверьте шаблон: `<image:logo>` без закрывающего слеша, имя точно как имя файла.
3. `/customtab preview` рисует header/footer ровно теми глифами, которые сейчас в паке; если превью
   показывает картинку, а у игрока её нет — пак не принят (шаг 5).
4. `/customtab status` в строке модуля `pack` печатает `glyphs=N, delivery=…, host=…`.

## 7. Анимированный GIF

Кадры запекаются в пак как отдельные глиф-прогоны: `resource-pack.assets.max-frames` (по умолчанию
16, максимум 64) ограничивает их число. Клиент листает кадры сам, перезагрузка пака не нужна.

- лишние кадры отбрасываются — в логе сборки остаётся предупреждение;
- все кадры должны быть одной ширины; форму задаёт первый кадр;
- темп фиксированный (`PackModule.FRAME_MILLIS` = 100 мс, 10 FPS): плата за кадр — байты в паке,
  а не пакеты в секунду.

## 8. Права

| Команда | Право |
| --- | --- |
| `/customtab` (любая подкоманда) | `customtab.admin` — объявлено в `plugin.yml` |
| `/customtab pack …` (любая из `build`, `status`, `list`, `use`, `send`) | `customtab.pack` |
| `/customtab image …` | `customtab.images` (импорт — `customtab.images.import`) |
| `/customtab reload` | `customtab.reload` |
| `/customtab diagnose`, `validate` | `customtab.diagnose` |
| `/customtab performance` | `customtab.performance` |
| `/customtab preview` | `customtab.preview` |
| `/customtab preset …` | `customtab.presets` |

Права выдаются по-настоящему, а не только показываются: каждая подкоманда вызывает
`CustomTabCommand.has(...)` и печатает `No permission: <право>` при отказе.
