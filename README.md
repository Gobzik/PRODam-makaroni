# Prodam Makaroni Backend

Backend-платформа для карточной игры (Triple Triad-подобная механика): профиль игрока, колоды, матчмейкинг/PvE/дружеские матчи, магазин бустеров и сезонный рейтинг.

Этот `README` — основная точка входа: что делает система, как устроена, как проверить ключевой сценарий и где смотреть детали.

## 1) Какую задачу решает backend

Система закрывает полный игровой цикл:
- регистрация/логин и профиль игрока;
- управление коллекцией и колодами;
- запуск матчей (`MATCHMAKING`, `BOT`, `FRIEND`);
- игровой магазин (покупка бустеров, экономические операции);
- сезонный рейтинг и админ-управление сезонами.

## 2) Архитектура системы

### Сервисы
- `User Service` (`:8082`) — пользователи, прогресс, друзья, колоды, внутренняя экономика.
- `Match Service` (`:8080`) — поиск/создание матча, ходы, правила, PvE с ботом.
- `Catalog Service` (`:8083`) — справочник карт и их параметры.
- `Shop Service` (`:8084`) — витрина, дроп-пулы, покупка бустеров.
- `Events Service` (`:8085`) — текущий сезон, лидерборд, сезонная статистика.

### Инфраструктура
- PostgreSQL на сервис (data isolation).
- Redis для hot-path/кэша (где применимо).
- Kafka для событий матчей.
- Внешний Bot API для PvE.

### Взаимодействие (кратко)
- Клиент -> `User/Match/Shop/Events` по REST (+ WS для матчей).
- `Match` -> `User` (контекст колоды/друзей), `Catalog` (статы карт), `Bot API` (ход бота).
- `Shop` -> `Catalog` (карты), `User` (экономика).
- `User` -> `Catalog` (обогащение карточных данных).

Подробная контейнерная схема: `C4_CONTAINER_LEVEL2.md`.

## 3) Модель данных

Ключевые сущности по доменам:
- Матчи: `Match`, `Move`, рейтинг игрока, модификаторы матча.
- Дружеские матчи: `FriendMatchInvite` (invite -> accept/reject).
- Пользователи: `User`, `Deck`, `CardOwnership`, `PlayerProgress`, дружба/запросы в друзья.
- Каталог: `Card`, версии карты, баланс-патчи.
- Магазин: `BoosterProduct`, `BoosterDropEntry`, `BoosterPurchase`.
- Сезоны: `Season`, `PlayerSeasonStats`.

ER-диаграмма всех БД:
- `er.svg` (в корне репозитория) — общая схема всех сервисов.

Где смотреть схему БД:
- `User Service/src/main/resources/db/migration/`
- `Match Service/src/main/resources/db/migration/`
- `Catalog Service/src/main/resources/db/migration/`
- `Shop Service/src/main/resources/db/migration/`
- `Events Service/src/main/resources/db/migration/`

## 4) Переходы состояний (основные)

### Match
- `SEARCHING` -> `STARTED` -> `IN_PROGRESS` -> `FINISHED`
- Альтернативно: `STARTED/IN_PROGRESS` -> `CANCELED`

### Friend invite
- `PENDING` -> `ACCEPTED` (создается матч)
- `PENDING` -> `REJECTED`

### Season
- активный сезон создается/обновляется;
- при rollover: текущий активный -> неактивный, новый -> активный; статистика переносится с reset рейтинга.

Дополнительные детали логики модификаторов матча: `MATCH_MODIFIERS_STATUS.md`.

## 5) Swagger / OpenAPI

Локально:
- Match: `http://localhost:8080/swagger-ui/index.html` (или `http://localhost:8080/swagger-ui.html`)
- User: `http://localhost:8082/swagger-ui.html`
- Catalog: `http://localhost:8083/swagger-ui/index.html` (или `http://localhost:8083/swagger-ui.html`)
- Shop: `http://localhost:8084/swagger-ui.html`
- Events: `http://localhost:8085/swagger-ui.html`

OpenAPI JSON (по сервисам):
- обычно `GET /api-docs` или `GET /v3/api-docs` (зависит от конфигурации сервиса).

## 6) Основной сценарий (end-to-end)

Рекомендуемый сценарий проверки:
1. Зарегистрировать/авторизовать пользователя в `User Service`.
2. Убедиться, что у игрока есть активная колода.
3. Запустить матч в `Match Service`:
   - `MATCHMAKING` — очередь/подбор,
   - `BOT` — мгновенный PvE,
   - `FRIEND` — отправка приглашения, матч создается только после accept вторым игроком.
4. Сделать несколько ходов, получить финальный результат.
5. Проверить изменение сезонной/игровой статистики через `Events Service` и/или `User Service`.
6. Купить бустер в `Shop Service` и проверить изменение инвентаря/монет в `User Service`.

## 7) Тестирование и контроль регрессий

Что покрыто:
- unit-тесты бизнес-правил (валидации, игровые правила, edge/negative cases);
- integration-тесты сервисных сценариев и persistence;
- регрессионные тесты на уже зафиксированные баги и инварианты.

Как команда проверяет, что изменения не ломают рабочий сценарий:
- локальный прогон `test` по каждому сервису;
- полный sweep по всем микросервисам перед интеграцией.

Команды:
```powershell
cd "Catalog Service"
.\gradlew.bat test --no-daemon --console=plain

cd "Events Service"
.\gradlew.bat test --no-daemon --console=plain

cd "Match Service"
.\gradlew.bat test --no-daemon --console=plain

cd "Shop Service"
.\gradlew.bat test --no-daemon --console=plain

cd "User Service"
.\gradlew.bat test --no-daemon --console=plain
```

## 8) Авторизация, интеграции, тестовые данные

### Авторизация
- Основные пользовательские API защищены JWT (`Authorization: Bearer <token>`).
- Публичные endpoint'ы ограничены и зависят от сервиса (health/docs и отдельные read-only ручки).

### Внешние/межсервисные интеграции
- Bot API (PvE).
- Межсервисные REST-вызовы (`Match <-> User/Catalog`, `Shop <-> User/Catalog`).
- Kafka (матч-события).

### Тестовые данные
- Во многих тестах используются in-memory фикстуры/seed в `@BeforeEach`.
- Для локальной разработки сервисы поднимаются через `docker-compose.yml`.

## 9) Запуск backend локально

Быстрый путь через Docker Compose:
```powershell
docker compose up -d --build
```

Для CI/CD deploy-override используется `docker-compose.deploy.yml` (с `Dockerfile.deploy` и prebuilt `app.jar`).

## 10) Ограничения и компромиссы

- Микросервисная схема повышает гибкость, но требует дисциплины контрактов и согласования версий API.
- Часть внутренних интеграций синхронна (REST), поэтому важны таймауты/ретраи и мониторинг.
- Конфигурация путей Swagger/OpenAPI между сервисами может отличаться.

---

## Где смотреть детали по каждому сервису
- `Catalog Service/README.md`
- `Events Service/README.md`
- `Match Service/HELP.md` (и код в `src/main`)
- `Shop Service/README.md`
- `User Service/README.md`

