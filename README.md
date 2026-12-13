# MoonEclips

Адаптивный сайт Minecraft Java-сервера MoonEclips на Next.js App Router, React и TypeScript.

## Запуск

```bash
npm install
npm run dev
```

Проверки и production-сборка:

```bash
npm run lint
npm run typecheck
npm run build
npm run start
```

## Где редактировать данные

- `src/config/site.ts` — основной адрес сервера, версии, контакты и навигация.
- `src/config/donate.ts` — цены, привилегии, их возможности и кейсы.
- `src/config/social.ts` — Telegram-ссылки и список TikTok-видео.
- `src/lib/telegram.ts` — загрузка трёх последних публикаций из публичного Telegram-канала; ISR обновляет страницу раз в 6 часов при следующем запросе. Если Telegram недоступен, показываются три сохранённые публикации.
- `public/images/moonlit-winter-blue.jpg` — иллюстрация главного экрана.
- `public/images/moonlit-connect-scene.jpg` — отдельная voxel-сцена для блока подключения.
- `public/images/mcicons/` — выбранные Minecraft-спрайты из проекта [MCicons](https://github.com/iMumd/mcicons), использованные в рангах и кейсах. Источник, состав и ограничения лицензии: `ASSET-NOTICE-MCICONS.md`.

Управление сайтом и сервера раздельное: `mooneclips.millida.host` — игровой адрес, а публичный домен сайта нужно указать отдельно через `NEXT_PUBLIC_SITE_URL` (см. `.env.example`). Без домена sitemap и robots используют текущий адрес запроса.

## Мониторинг и покупки

`/api/server-status` получает статус Java-сервера из Minecraft Status API, нормализует ответ, кэширует результат на сервере и сообщает `unknown`, если источник недоступен. Повторные ручные обновления ограничены защитным интервалом. Клиент опрашивает endpoint каждые 45 секунд.

Магазин не принимает оплату. Кнопки покупки валидируют игровой ник и открывают Telegram с подготовленным сообщением администратору. Новости и TikTok-контент остаются пустыми, пока владелец не добавит реальные публикации или ролики в конфигурацию.
