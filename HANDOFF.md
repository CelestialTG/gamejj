# Передача разработчику / ИИ: аудит, карты и вторая часть

Это задание для работы с проектом игры. Сначала изучи действующий код и серверную Cloudflare-версию. Не считай, что этот статический прототип и production имеют одинаковые маршруты или общую систему сессий.

## Важные ограничения

- Не перезаписывай действующий Cloudflare Worker/Pages Functions, схему KV, персональные маршруты и cookie без анализа и обратной совместимости. В этой копии серверного кода с персональными ссылками нет.
- Не включай личные ссылки игроков, cookie, идентификаторы сессий, ключи или токены в отчёты, URL сторонних сервисов и репозиторий.
- Для защиты прогресса и ответов от обхода нужна проверка на сервере. `localStorage`, JavaScript, `robots.txt` и скрытые ссылки не являются защитой.
- Не утверждай, что копирование или использование ИИ можно полностью запретить. Не отключай выделение текста на первой странице: оно используется в загадке.

## Статус прототипа

Маршрут: `index.html` → `next.html` → `signal.html` → `book.html` → `levels.html` → `links/index.html` → `geo.html` → `part2.html` → `part3.html`.

- В `geo.html` — семь географических заданий и таймер до **19 декабря 2026 года 13:11:13 UTC**. После прохождения семи этапов и окончания таймера видна ссылка **Continue**.
- `part2.html`, `part2-data.js`, `part2.js` и `part2.css` — статический прототип второй части с 35 заданиями. Таймер не публикует новый контент автоматически. Проверки и ответы находятся в клиентских файлах: перед публичным запуском перенести проверку на сервер и проверить доступ по личным сессиям.
- Во второй части общий отсчёт с 19 декабря 2026 года 13:11:13 UTC до 20 декабря 2026 года 13:11:13 UTC. Ссылка на третью появляется при завершённых 35 заданиях и истёкшем таймере; третья часть содержит 40 заданий и финальную страницу LostEarth.
- Проверки времени, прогресса и доступности страниц сейчас клиентские. Их можно обойти, а часы на устройстве могут быть неверными. Реальное время открытия и право доступа проверяй на сервере.
- Прогресс локального прототипа хранится в `localStorage`: обычная перезагрузка не сбрасывает его, но смена браузера/устройства, очистка данных или приватный режим могут привести к потере. Это не заменяет KV.
- Ссылка продолжения расположена в `geo.html`, а не в последней странице архива: таймер перенесён в конец географической цепочки.

## Что проверено здесь

Проверки проведены для файлов этой ветки, не для действующего Cloudflare-деплоя. Дата проверки: 16 декабря 2026 UTC.

1. `node tests/flow.test.cjs` — симуляция отправки кодов пчелы, аудио и книги; в книге 24 расшифрованных слова.
2. `node tests/progress.test.cjs` — симуляция прохождения цепочек, повторной загрузки и границы таймера. Это не тест реального браузера или сети.
3. `python3 tests/morse.test.py` — аудио `signal.wav` декодируется как `ALIGNS`.
4. `python3 tests/links.test.py` — статические локальные ссылки/ресурсы существуют. Скрипт не проверяет динамические маршруты, внешние страницы и их доступность в браузере.
5. Геометрия шестого геоэтапа: большие круги пересекаются в `(0°, 30° E)` и в антиподе `(0°, 150° W)`; условие выбирает восточное полушарие.
6. Три справочные страницы UNESCO открылись при извлечении текста: [Machu Picchu](https://whc.unesco.org/en/list/274/), [Stonehenge и Avebury](https://whc.unesco.org/en/list/373/), [Sydney Opera House](https://whc.unesco.org/en/list/166/). Координаты в игре округлены; названия станций и история сигнала вымышлены.
7. QR `map-qr.svg` побайтно совпал с QR, заново сгенерированным из ссылки Google Maps в `next.html` тем же генератором и настройками. Сканирование реальной камерой, в разных браузерах и на разных экранах **не проверено**.

8. `node tests/part2.test.cjs` проверяет прохождение и восстановление 35 этапов в симуляции; `python3 tests/part2-solutions.py` независимо пересчитывает ответы. Локальный Chromium прошёл 35 этапов на ширинах 375 и 1440 px, проверил переключатели, текстовую расшифровку и перезагрузку. Проверка production не проводилась.
9. Для второй части проверены координаты по картам UNESCO: [Angkor](https://whc.unesco.org/en/list/668/maps/), [Chichén Itzá](https://whc.unesco.org/en/list/483/maps/), [Rapa Nui](https://whc.unesco.org/en/list/715/maps/). Это реальные объекты; игровые станции вымышлены. Координаты округлены.

## Приоритет: проверить карту и все ссылки

Владелец в основном использует **Google Maps**. На странице `next.html` QR и ссылка `id="qr"` должны вести на согласованный им Google Maps / Street View URL (адрес уже находится в `href` элемента). Не заменяй точку и не удаляй параметры без согласования с владельцем.

- При текстовом извлечении этой ссылки Google вернул сообщение **“No Street View imagery available here”**. Это не доказывает, что панорама не работает в обычном браузере. Вручную проверь на телефоне и ПК: открывается ли правильное место и именно нужная панорама, а не только карта. При неработающей панораме согласуй с владельцем новый адрес.
- QR показывается размером до 160 px на 3 секунды. Он плотный (версия 15, 77 модулей без полей), поэтому обязательно проверь реальное сканирование. Если оно неустойчиво, предложи размер, продолжительность или повторный показ, не меняя содержимое ссылки без согласования.
- У всех трёх геоисточников проверь внешние ссылки и при необходимости добавь отдельные **рабочие Google Maps-ссылки** для тех же точек: P `-13.185,-72.533`; S `51.179,-1.825`; O `-33.857,151.215`. Сохрани источники UNESCO для проверки географических фактов. Не добавляй пользовательские данные в сторонние URL.
- Пройди все переходы и ссылки в интерфейсе: страницы загадок, архив и его RED/BLUE-ссылки, возврат из архива, геоисточники, QR, продолжение после таймера. В Arena внешние вкладки могут блокироваться: проверь фактический Cloudflare-домен отдельно.
- Проверь наличие `signal.wav`, `map-qr.svg`, `progress.js`, `links/style.css` и всех HTML-файлов после развёртывания. Обрати внимание на относительные пути и их разрешение на персональных маршрутах `/s/...`: не считай, что пути статического прототипа автоматически подходят production.

## Интеграция и приёмка

1. Изучи существующие серверные маршруты, KV-ключи и cookie. Сохрани доступ существующим игрокам и их прогресс. Сделай резервную копию или безопасную стратегию миграции до изменений состояния.
2. Сопоставь этапы, страницы, статические ресурсы и ответы с реальными персональными маршрутами. Перенеси проверку ответов и разблокировку этапов на сервер; не отправляй будущие ответы и приватные данные в клиент до необходимости.
3. На сервере проверь срок открытия второй части по доверенным UTC-часам, завершение первой части и привязку к правильной сессии. Повторное обновление и прямой URL не должны обходить проверку. В KV учитывай согласованность и конкурентные запросы; при необходимости используй подходящее атомарное хранилище.
4. Проверь минимум две изолированные сессии: игрок А не открывает этапы игрока Б; обновление, переход назад и повторная отправка не теряют прогресс и не перескакивают этапы. Проверь срок действия cookie, ошибки хранилища и повторное открытие браузера.
5. Проверь доступность с клавиатуры, мобильный и десктопный размеры, сканирование QR, воспроизведение и декодирование аудио, работу без лишних запросов и консоль браузера. Проверь подсказки и однозначность ответов как независимый решатель.
6. Проверь до срока, ровно в срок и после срока: кнопка Continue появляется только у завершившего первую часть; она открывает опубликованную вторую часть. Убедись, что на сервере доступна именно проверенная версия второй части.
7. Отдельно проверь ссылки и адреса на реальном preview/deployment Cloudflare. Зафиксируй, что проверено, что не работает и что блокирует запуск. Не объявляй сервер защищённым без проверки его кода и настроек.

Не отправляй изменения в production, не меняй Cloudflare-настройки и не публикуй секреты без отдельного подтверждения владельца.

## Part 3

Implemented 40 stages in `part3-data.js` and `part3.js`, including chained cipher keys, a per-browser longitude and antipode, five control puzzles, notes, hints, progressive colour and `final.html` as the LostEarth server page. Entry retains the part 2 completion and UTC deadline gate. All checks and answers remain client-side and are bypassable. Current part 3 uses locally stored Minecraft thumbnails; their texture reuse rights require independent verification (see `assets/minecraft/ATTRIBUTION.md`). Browser storage loss loses the assigned longitude and notebook. Test: `node tests/part3-solutions.cjs`; browser smoke-test all 40 stages, reload and final page at desktop and mobile widths.

### Linked evidence update

Added self-contained local documents in `evidence/` for part 2 stages 2 and 11, and part 3 stages 6 and 9. Part 2 stage 2 uses `vendor/qrcode.js` to encode a same-origin URL dynamically; an explicit non-scanning link targets the same packet. Part 2 stage 11 sorts crossed logbook notes by timestamp. Part 3 stage 6 has keyboard/touch card movement; stage 9 rotates four shards using buttons, revealing the mirrored sequence. Existing answer values and dependent stages are unchanged. This is not server-side secrecy; move validation and gated evidence delivery to the user's backend. `tests/part2-solutions.py` independently reads the packet/logbook instead of the old inline evidence. Browser-tested all four flows, including decoding the QR with jsQR, at 375px and 1440px. Existing first-part Google Maps QR was not changed.

### Longer investigations

Part 2 stage 12 is now a four-station investigation (`evidence/dispatch*.html`, `relay.js`), including a relay, timestamp ordering and a dynamically generated QR. Part 3 stage 12 is a four-room bit investigation (`evidence/bit-archive.html`, `bits-*.html`, `bit-board.js`) including decoy seals, a QR and a 32-button board. QR links are same-origin and have ordinary-link fallbacks. Answers remain unchanged; sessionStorage saves board settings when available. `python3 tests/evidence-solutions.py` checks both solutions against the actual files. Playwright tested both complete flows and decoded both QR images at widths 375/1440, including board reload. Secrecy and validation are still client-side for the user to integrate with their own backend.

### Library update

The first 200 four-page books in `evidence/library-books-data.js` come from `drafts/archive-200-source.txt`; all four pages of the 190 solvable books are transformed with their assigned cipher. Ten sealed books contain ciphertext with their pads discarded; plaintext drafts still exist in the repository. Overall there are 4,000 easy, 750 medium and 250 sealed entries; the rest of the content remains generated. Easy schemes are distributed 1,000 each, medium schemes 250 each. The playable trail preserves the 48 indexed positions and 12/12 split. See `node tests/library.test.cjs`; client-side code, local source drafts and validation do not provide secrecy. Browser tests covered the full trail and two sample QR images; no phone or external video playback was verified.

### Library audit

All 250 sealed books now have four distinct stored hexadecimal ciphertext pages (`evidence/library-sealed.js`); one-time pads were discarded. This is not a secrecy guarantee: authored drafts, template source and answer checking are present in the client repository. Each book page now has a direct shareable URL, and storage failures are reported instead of silently hiding the missing last-book save. `tests/library.test.cjs` checks every section's 160/30/10 split, 1,000 sealed pages, 200 authored records (190 decryptable and ten sealed), both complete keys, guide records and every next link. Chromium was used at 375 and 1440px to traverse the full trail, check disabled storage, direct links and return to the next stage; decoded one QR of each type programmatically. No external YouTube playback, real phone scanning, or playtime measurement was verified.

### Archive key submission

Stage 11 submits the three ordered archive keys directly through the receiver (`archive-keys.js`, `part3.js`). The library no longer presents a second lock or reveals an intermediate stage-submission word. The archive seal stored in `part3Notes[10]` remains CLOCK so stages 12, 13 and later references continue to work; it is shown as a recovered record after successful submission. Single-word CLOCK is not accepted at stage 11. See `tests/part3-archive.test.cjs`. Validation and keys are still client-side and need a backend for actual enforcement.

Fake archive QR codes now point to `evidence/troll.html`, which displays only the locally stored Rick Astley video still and does not load YouTube. The image was obtained from a Nerdist article (https://nerdist.com/article/rickroll-rick-astley-never-gonna-give-you-up-one-billion-views-youtube/); reuse rights for the music-video still are not confirmed and should be checked before publication. No AI-generated image was used.
