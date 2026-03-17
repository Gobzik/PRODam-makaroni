# Events Service

Сервис сезонного экрана и рейтинга.

## Что реализовано

- `GET /api/v1/season/current` — данные текущего сезона, топ игроков, позиция текущего пользователя (требует JWT).
- `PUT /api/v1/admin/season` — создать/обновить активный сезон (требует JWT).
- `POST /api/v1/admin/season/rollover` — закрыть текущий и открыть новый сезон с reset рейтинга (требует JWT).
- `POST /api/v1/admin/season/stats` — upsert сезонной статистики игрока (требует JWT).

## Основные настройки

`src/main/resources/application.yaml`:

- `server.port=8085`
- `events.auth.jwt-secret` — секрет для проверки JWT подписей

## Локальный запуск

```powershell
cd "Events Service"
.\gradlew.bat bootRun
```

Проверка:

```powershell
Invoke-RestMethod http://localhost:8085/actuator/health | ConvertTo-Json -Compress
```

Swagger UI:

```text
http://localhost:8085/swagger-ui.html
```

## Тесты

```powershell
cd "Events Service"
.\gradlew.bat clean test --no-daemon
```

