# gamejj

Статический прототип охоты за загадками. Страницы: `index.html` → `next.html` → `signal.html` → `book.html` → `levels.html` → `links/index.html` → `geo.html` → `part2.html` → `part3.html`. После географических заданий таймер ведёт отсчёт до 19 декабря 2026 года, 13:11 UTC; после окончания появляется ссылка на вторую часть. Во второй части 35 заданий. Общий 24-часовой отсчёт до третьей части идёт с 19 декабря 2026 года 13:11:13 UTC до 20 декабря 2026 года 13:11:13 UTC. После окончания отсчёта и прохождения второй части появляется ссылка на третью. В третьей части 40 заданий; после прохождения открывается страница сервера LostEarth. Таймер не публикует обновления автоматически.

## Быстрое размещение на Cloudflare Pages

1. Убедитесь, что актуальные изменения **закоммичены и загружены на GitHub** в ветку `arena/c5587c12-gamejj`: изменения в рабочей папке сами в Cloudflare не попадают.
2. Откройте Cloudflare → **Workers & Pages → Create → Pages → Connect to Git**, подключите репозиторий `CelestialTG/gamejj` и выберите нужную ветку. Для проверки создайте отдельный проект, не перезаписывая существующий production с KV или личными ссылками.
3. Framework preset: **None**; Build command: пусто; Build output directory: `.` (корень). Запустите развёртывание и откройте полученный адрес `pages.dev`. Если поле команды нельзя оставить пустым, используйте `exit 0`.
4. На финальной странице игрок указывает ник, подтверждает его и сам делает скриншот карточки. Бот, токены и серверная отправка не нужны. Время считается от первого выделения `hello` до последнего ответа, с паузами; если начало не сохранилось, написано «Нет данных».
5. Для проверки пройдите игру в одном браузере, не очищая данные сайта. Части открываются по UTC-датам, указанным ниже; публикация не запускается таймером автоматически.

**Важно:** публикация всего корня также делает доступными исходный код, ответы, `docs/`, `drafts/` и служебные материалы. Сайт не скрывает решения. Подтверждённый ник сохраняется только в localStorage: обычное обновление или возврат назад его не сбрасывают, но пользователь может очистить или изменить данные браузера, а скриншот — подделать. Для реальной проверки нужен сервер и подтверждение личности.

## Локальный запуск и проверка

```sh
python3 -m http.server 4173
```

Откройте `http://localhost:4173/`. Требования для автоматической проверки прогресса: Node.js без дополнительных пакетов.

```sh
node tests/flow.test.cjs
node tests/intro.test.cjs
node tests/progress.test.cjs
node tests/part3-solutions.cjs
node tests/part3-independent.test.cjs
node tests/part3-archive.test.cjs
node tests/library.test.cjs
python3 tests/evidence-solutions.py
python3 tests/morse.test.py
python3 tests/links.test.py
node tests/part2.test.cjs
python3 tests/part2-solutions.py
python3 tests/part1-solutions.py
```

Автоматические тесты в репозитории моделируют JavaScript и хранилище, но не Cloudflare. Дополнительно весь путь второй части был вручную автоматизирован в локальном Chromium; production-деплой не проверялся.

## Сохранение прогресса

Прогресс входа, текущая страница, десять уровней, пять заданий архива, семь географических заданий и вторая часть записываются в `localStorage` браузера на том же домене. После обновления или повторного открытия главной страницы игрок возвращается к последней посещённой странице; прогресс по уровням восстанавливается.

Это защита от случайного сброса, **не защита от обхода**. Данные можно изменить или удалить в браузере, они не переносятся между устройствами, доменами, браузерами или приватными сессиями. При очистке данных сайта или блокировке `localStorage` прогресс не сохранится. Если страница открыта сразу по прямой ссылке, это не проверяется как право доступа.

В этой копии репозитория **нет** описанной ранее Cloudflare KV-сессии, cookie, Worker/Pages Functions и правил выдачи личных ссылок. Не заменяйте ею существующее приложение с личными ссылками: так можно потерять его функциональность. Для интеграции и надёжного серверного сохранения нужны исходники действующего приложения и его схема KV. Никакие изменения этой копии не меняют конфигурацию Cloudflare.

## Cloudflare Pages: отдельный тестовый проект

1. В GitHub откройте ветку `arena/c5587c12-gamejj` репозитория `CelestialTG/gamejj` и убедитесь, что в ней есть последние изменения.
2. В Cloudflare откройте **Workers & Pages**, создайте отдельный проект Pages и подключите этот репозиторий. Не выбирайте существующий production-проект с личными сессиями для перезаписи.
3. В настройках сборки выберите отсутствие фреймворка, оставьте команду сборки пустой и укажите корень проекта (`.`) как директорию готовых файлов. Настройте нужную ветку как production branch либо используйте preview-ветку по правилам вашего проекта.
4. Запустите развёртывание. На выданном Cloudflare адресе проверьте переходы, QR, звук, каждую форму и повторное открытие сайта после обновления. Для полноценной проверки сохранения закройте и откройте ту же вкладку или браузер без очистки данных сайта.
5. Сверьте UTC-даты и убедитесь, что нужная версия всех страниц уже опубликована: таймеры не выполняют публикацию автоматически.

Настройки в интерфейсе Cloudflare могут измениться. Этот репозиторий не содержит подключение к вашему аккаунту и не развёртывает сайт самостоятельно.

## Копирование, автоматизация и ИИ

Полностью запретить копирование и использование ИИ невозможно: видимые пользователю текст, изображения, аудио и код можно скопировать или сфотографировать. Ответы и логика проверки в этом прототипе доступны в браузерном коде. Не храните в нём секреты и не используйте его как защиту призов или персональных данных.

`robots.txt` просит некоторые поисковые и AI-краулеры не сканировать сайт. Это добровольное правило, а не блокировка; оно не остановит несоблюдающих его ботов, скриншоты или ручное копирование. Для значимых призов нужна серверная авторизация и проверка ответов, контроль попыток, а также анализ угроз и конфигурации Cloudflare. Даже эти меры не гарантируют защиту от ИИ. Не отключайте выделение текста: на первом экране оно нужно для подсказки к таймеру.

Инструкция для разработчика и результаты аудита: [HANDOFF.md](HANDOFF.md). Она не содержит приватных ключей, но доступна вместе с файлами проекта.

### Part 3 — The Receiver

`part3.html` opens after all 35 stages of part 2 and 20 December 2026, 13:11:13 UTC. It contains 40 stages (10 easy, 10 medium, 10 hard, 5 very hard, 5 control), progressive colour, hints and an in-browser notebook. A per-browser meridian changes the geography chain; preserve browser storage to keep its coordinates and notes. Completing the control stages opens `final.html`, the LostEarth server page with connection information and a locally stored elapsed time for the whole game. `part3-data.js` contains the puzzle material and `part3.js` handles progress. `node tests/part3-solutions.cjs` checks cipher and control chains.

Part 3 and the server page use local Minecraft item thumbnails from the Webisso/minecraft-item-icons repository; see assets/minecraft/ATTRIBUTION.md for provenance and the texture-rights caveat. As with the rest of the static site, progress, answers, randomization and date checks are client-side; they are convenience features, not protection against AI, tampering or automated access. Enforce access and validation server-side if required.

### Linked evidence puzzles

Four stages now use separate local evidence pages without changing their answers or the existing stage counts: part 2 stage 2 (archive, dynamically generated QR and a phone-free link to the same packet) and stage 11 (marked logbook records), plus part 3 stage 6 (reorder timestamped cards) and stage 9 (rotate four shards). The controls work by mouse, touch and keyboard; the original first-part Google Maps QR is unchanged. The new QR encodes the current host's packet URL, so it works on the published site without hardcoding a domain. On a temporary preview, the destination must be accessible on the scanning device; use the link underneath if not. `vendor/qrcode.js` is MIT-licensed; the license is in `vendor/QR-LICENSE.txt`.

All evidence pages and answers are currently client-side. The user plans to move validation and sensitive puzzle data to their own server; the QR destination and linked records must be integrated with that server-side access control if secrecy is required.

Two further longer investigations use the same linked-evidence system: part 2 stage 12 (four dispatch stations, including a relay and a QR) and part 3 stage 12 (four rooms, decoy seals, QR and a 32-switch reconstruction board). All controls also support keyboard, and QR destinations have ordinary-link alternatives. The bit board uses sessionStorage when available, but the player can reconstruct it again if storage is unavailable. `python3 tests/evidence-solutions.py` independently checks both chains from their evidence records. Their answers and subsequent dependencies are unchanged.

The part 3 stage 11 archive has 25 real sections of 200 four-page books and five fake sections. The first 200 use the authored drafts; the remaining entries are generated from templates. Difficulty is 4,000 easy, 750 medium and 250 sealed. Run `node tests/library.test.cjs` to verify counts, recoverable draft pages, fragments and the route. Contents and validation are client-side; move sensitive material to a backend before publication if secrecy matters. No measured 30-hour completion time is claimed.

Part 3 stage 11 now accepts the three archive keys directly on the stage page. Its old single-word shortcut is no longer accepted there. On success the archive seal is recorded in notes for dependent later stages. `node tests/part3-archive.test.cjs` checks this transition. This is client-side validation, not protection against manipulation; server-side enforcement remains necessary.
