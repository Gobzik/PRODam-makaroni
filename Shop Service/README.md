# Shop Service

`Shop Service` реализует магазин и экосистемные задания:
- витрина бустеров;
- покупка бустеров с вероятностным выпадением карт;
- симуляция прогресса заданий экосистемы;
- idempotent claim награды за задания;
- admin API для настройки ассортимента и дроп-пулов.

## Основные endpoint-ы

Публичные:
- `GET /api/v1/shop/storefront`

Пользовательские (Bearer JWT):
- `POST /api/v1/shop/boosters/{boosterId}/purchase`
- `GET /api/v1/ecosystem/tasks`
- `POST /api/v1/ecosystem/tasks/{taskId}/simulate`
- `POST /api/v1/ecosystem/tasks/{taskId}/claim`

Админские (`X-Internal-Token`):
- `GET /api/v1/admin/shop/boosters`
- `POST /api/v1/admin/shop/boosters`
- `GET /api/v1/admin/shop/boosters/{boosterId}/drop-pool`
- `PUT /api/v1/admin/shop/boosters/{boosterId}/drop-pool`
- `GET /api/v1/admin/ecosystem/tasks`
- `POST /api/v1/admin/ecosystem/tasks`

## Интеграции
- `Catalog Service`: валидация и обогащение карточек
- `User Service`: внутренний idempotent endpoint экономики `/api/v1/internal/economy/apply`

## Локальный запуск

```powershell
.\gradlew.bat bootRun
```

## Тесты

```powershell
.\gradlew.bat test
```

