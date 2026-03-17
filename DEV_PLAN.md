# План разработки PRODFINAL2026

> На основе `PROJECT_STRUCTURE.md` и технического задания `Triple_Triad_PROD-1.pdf`

---

## Легенда

| Метка | Смысл |
|-------|-------|
| 🔴 P0 | Критично — блокирует демо/E2E |
| 🟠 P1 | Высокий приоритет — требования ТЗ |
| 🟢 P2 | Средний приоритет — качество и UX |
| 🟣 P3 | Mock → Real, инфраструктура |
| `[BE]` | Backend |
| `[MOB]` | Mobile (Android) |
| `[ML]` | ML Service |

---

## 🔴 P0 — Блокирующие проблемы PvP

### 2. Combo capture — полная реализация `[MOB]` `[BE]` `[ML]`

**Проблема:** Режим Combo задекларирован в ML-схемах и UI, но логика захвата цепочки не завершена.

**Что делать:**
- `BotMatchDataSource`: реализовать рекурсивный обход соседних карт после захвата
- ML-бот (`/match/{match_id}/bot-move`, режим `combo`): убедиться, что возвращается корректная цепочка захватов
- Match Service: верифицировать, что сервер принимает и фиксирует combo-ходы в `MoveEntity`
- Синхронизировать логику с клиентской анимацией захвата

---

### 3. `Thread.sleep` → `delay()` в `BotMatchDataSource` `[MOB]`

**Проблема:** `BotMatchDataSource.makeBotMove()` использует `Thread.sleep(800)` — блокирует поток Coroutine.

**Что делать:**
- Заменить `Thread.sleep(800)` на `delay(800)` (suspend-функция из `kotlinx.coroutines`)
- Убедиться, что функция помечена как `suspend`

---

## 🟠 P1 — Требования ТЗ (E2E-маршрут)

### 6. Экосистема → реальное получение карт `[BE]` `[MOB]`

**Проблема:** `EcosystemRepositoryImpl` — Mock. По ТЗ: игрок получает карты за действия в экосистеме банка.

**Что делать:**
- Реализовать симуляцию в User Service или Reward Service: cron-job или Kafka-event раздаёт карты по триггеру
- API: `GET /api/v1/ecosystem/rewards` — список доступных наград; `POST /api/v1/ecosystem/claim` — получить награду
- Мобилка: подключить `EcosystemRepositoryImpl` к реальному API, показывать уведомление и обновлять `CollectionScreen`

---

### 7. Магазин — покупка и продажа карт за валюту `[BE]` `[MOB]`

**Проблема:** `ShopRepositoryImpl` — Mock. По ТЗ: карты можно покупать и продавать за валюту.

**Что делать:**
- Catalog Service: добавить `GET /api/v1/shop/lots` — список доступных лотов с ценами
- User Service: добавить `POST /api/v1/shop/buy` (списать валюту, добавить карту) и `POST /api/v1/shop/sell` (добавить валюту, убрать карту)
- Мобилка: подключить `ShopScreen` и `ShopRepositoryImpl` к реальным эндпоинтам, проверять баланс перед покупкой

---

### 8. Сезон и рейтинг — реальные данные `[BE]` `[MOB]`

**Проблема:** `SeasonRepositoryImpl` — Mock. `PlayerRatingEntity` и логика рейтинга в Match Service есть, но не отдаются в сезонном контексте.

**Что делать:**
- Match Service: реализовать `GET /api/v1/season/current` (границы сезона, топ игроков) и `GET /api/v1/leaderboard`
- Admin API: `PUT /api/v1/admin/season` — настройка границ сезона
- Мобилка: подключить `SeasonScreen` к реальному API, отображать позицию игрока, таблицу лидеров и дату окончания сезона

---

## 🟢 P2 — Качество и UX

### 9. Пагинация в `CollectionScreen` `[MOB]`

**Проблема:** Hardcoded лимит 20 карт.

**Что делать:**
- Catalog `GET /cards` поддерживает `limit` и `offset` — использовать их
- Реализовать `LazyColumn` с триггером загрузки следующей страницы при достижении конца списка
- Добавить индикатор загрузки внизу списка

---

### 10. `collectAsState()` → `collectAsStateWithLifecycle()` `[MOB]`

**Проблема:** `TutorialViewModel` и, возможно, другие screens нарушают правило проекта.

**Что делать:**
- Найти все вхождения `collectAsState()` в `feature/` (grep по проекту)
- Заменить на `collectAsStateWithLifecycle()` во всех feature screens

---

### 11. Room DB — offline-first кэш `[MOB]`

**Проблема:** Room 2.8.4 подключён, но не задействован.

**Что делать:**
- Реализовать DAO и Entity для карт коллекции и колод
- `CollectionScreen` и `DeckScreen`: при открытии показывать кэш из Room, в фоне обновлять с сервера и писать в Room
- Стратегия: `NetworkBoundResource` или аналог

---

### 12. Друзья — реализация реального API `[MOB]` `[BE]`

**Проблема:** `FriendsRepositoryImpl` — Mock. User Service уже имеет нужные эндпоинты.

**Что делать:**
- Подключить `FriendsRepositoryImpl` к `/api/v1/players/{playerId}/friends` (GET / POST / DELETE)
- Реализовать `FriendlyMatchScreen`: поиск игрока по ID, отправка вызова через Match Service `POST /api/v1/matches/find` с явным `opponentId`
- Показывать профиль друга (рейтинг, статистика)

---

### 13. Elemental режим — стихии на поле и картах `[BE]` `[MOB]` `[ML]`

**Проблема:** Elemental задекларирован в ML-схемах и UI, логика не реализована.

**Что делать:**
- Match Service: при создании матча с режимом `elemental` — случайно расставить стихии на ячейках `GameBoard`, сохранить в `MatchEntity`
- Мобилка: отображать стихию на ячейке поля, показывать бонус/штраф при наведении карты
- ML-бот: при `bot-move` режим `elemental` учитывать стихии при выборе хода
- Уточнить правило: +1/-1 к значению карты при совпадении/несовпадении стихии

---

### 14. Матчмейкинг через ML — интеграция `[BE]` `[ML]`

**Проблема:** ML `/matchmaking/find` реализован, но неясно, что он полноценно задействован в PvP-потоке.

**Что делать:**
- Match Service: при `POST /api/v1/matches/find` — запрашивать ML `/matchmaking/find` для подбора соперника по рейтингу
- Добавить fallback на random-очередь при недоступности ML (таймаут 500 мс)
- Логировать источник матча (`ml_matched` / `random_queue`) в `MatchEntity`

---

## 🟣 P3 — Инфраструктура и безопасность

### 15. HTTPS — убрать cleartext для production `[BE]` `[MOB]`

**Проблема:** `network_security_config.xml` разрешает cleartext для `89.169.183.235`.

**Что делать:**
- Добавить TLS на nginx/балансировщик перед микросервисами
- На мобилке: перенести cleartext-исключение в `debug/` build variant, убрать из `release`
- Обновить Base URL в `ApiConstants.kt` на `https://` для release-билда

---

### 16. `INTERNAL_TOKEN` — вынести в BuildConfig / Secrets `[BE]` `[MOB]`

**Проблема:** Риск захардкоженного токена для Catalog admin API.

**Что делать:**
- Android: передавать через `BuildConfig.INTERNAL_TOKEN` из `local.properties` (не коммитить в git)
- Backend: читать из переменной окружения `CATALOG_INTERNAL_TOKEN`, передавать через `.env` или K8s Secret
- Добавить ротацию токена без перезапуска сервисов

---

### 17. Flyway-миграции для Match Service `[BE]`

**Проблема:** Match Service использует `ddl-auto: update` вместо Flyway — схема не версионируется.

**Что делать:**
- Перевести на Flyway по образцу User Service и Catalog Service
- Написать начальную миграцию `V1__init.sql` из текущей схемы (`MatchEntity`, `MoveEntity`, `PlayerRatingEntity`, `MatchResultRewardEntity`)
- Установить `ddl-auto: validate` после перехода

---

### 18. Reward Service — включить в docker-compose `[BE]`

> Зависит от п.4

**Что делать:**
- Добавить в `docker-compose.yml`: `reward-service`, `reward-postgres` (отдельный порт), `reward-redis`
- Добавить в `docker-compose.deploy.yml` с переменными окружения из `.env`
- Прописать health-check и depends_on (kafka, reward-postgres)

---

## Сводная таблица

| # | Задача | Приоритет | Компонент | Зависимость |
|---|--------|-----------|-----------|-------------|
| 1 | WebSocket / continuous polling PvP | 🔴 P0 | MOB, BE | — |
| 2 | Combo capture | 🔴 P0 | MOB, BE, ML | — |
| 3 | Thread.sleep → delay() | 🔴 P0 | MOB | — |
| 4 | Reward Service реализация | 🟠 P1 | BE | — |
| 5 | ResultScreen реальные данные | 🟠 P1 | MOB | #4 |
| 6 | Экосистема → карты | 🟠 P1 | BE, MOB | #4 |
| 7 | Магазин покупка/продажа | 🟠 P1 | BE, MOB | #4 |
| 8 | Сезон и рейтинг | 🟠 P1 | BE, MOB | — |
| 9 | Пагинация CollectionScreen | 🟢 P2 | MOB | — |
| 10 | collectAsStateWithLifecycle | 🟢 P2 | MOB | — |
| 11 | Room DB offline-first кэш | 🟢 P2 | MOB | — |
| 12 | Друзья реальное API | 🟢 P2 | MOB, BE | — |
| 13 | Elemental режим | 🟢 P2 | BE, MOB, ML | — |
| 14 | Матчмейкинг через ML | 🟢 P2 | BE, ML | — |
| 15 | HTTPS / убрать cleartext | 🟣 P3 | BE, MOB | — |
| 16 | INTERNAL_TOKEN в Secrets | 🟣 P3 | BE, MOB | — |
| 17 | Flyway для Match Service | 🟣 P3 | BE | — |
| 18 | Reward Service в docker-compose | 🟣 P3 | BE | #4 |
