# Catalog Service

MVP сервис справочника карт для игровой платформы.

## Что реализовано
- `POST /api/v1/admin/cards` - создание новой карты (внутренний endpoint).
- `GET /api/v1/cards` - список карт с фильтрами и пагинацией.
- `GET /api/v1/cards/{id}` - карточка по id.
- `PATCH /api/v1/admin/cards/{id}` - баланс-патч с аудитом и версионированием.
- PostgreSQL как source of truth (`cards`, `card_versions`, `balance_patches`).
- Redis cache-aside для чтения и инвалидация кеша после патчей.
- Доменные правила внутри каталога: `RarityRules`, `BalanceRules`, `SynergyRules`.

## Локальный запуск
```bash
./gradlew bootRun
```

## Тесты
```bash
./gradlew test
```

## Переменные и конфиг
Базовый конфиг находится в `src/main/resources/application.yaml`.
Для тестов используется `src/test/resources/application-test.yaml` (H2 + cache disabled).

## Пример patch-запроса
```json
{
  "topPower": 6,
  "rightPower": 5,
  "bottomPower": 6,
  "leftPower": 5,
  "reason": "Balance update",
  "authorId": "admin-1"
}
```

Обязательный заголовок для админ-патча: `X-Internal-Token`.

