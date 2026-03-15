# User Service

`User Service` реализует USERS-контур для игры: регистрация по телефону (OTP-only), профиль, коллекция карт, колоды, прогресс и аудит.

## Что реализовано

- OTP-only auth: `requestOtp`, `verifyOtp`, `refreshToken`
- Хранение долгоживущих данных в PostgreSQL
- OTP-сессии и rate limits в Redis (TTL)
- API для `profile`, `cards`, `decks`, `progress`
- Internal API для аудита (`/api/v1/internal/audit`)
- Flyway-миграции
- Health endpoint

## Основные эндпоинты

- `POST /api/v1/auth/otp/request`
- `POST /api/v1/auth/otp/verify`
- `POST /api/v1/auth/token/refresh`
- `GET /api/v1/profile/me`
- `PATCH /api/v1/profile/me`
- `GET /api/v1/cards`
- `GET /api/v1/decks`
- `POST /api/v1/decks`
- `PUT /api/v1/decks/{deckId}`
- `POST /api/v1/decks/{deckId}/activate`
- `GET /api/v1/progress`
- `GET /api/v1/internal/audit` (требует `X-Internal-Token`)
- `GET /api/v1/health`

## Локальный запуск

1. Подними PostgreSQL и Redis (или через общий `docker-compose.yml`).
2. Проверь настройки в `src/main/resources/application.yaml`.
3. Запусти сервис:

```bash
./gradlew bootRun
```

Для Windows PowerShell:

```powershell
.\gradlew.bat bootRun
```

## Тесты

```powershell
.\gradlew.bat test
```

Тесты используют `application-test.yaml` (H2, Flyway отключен).

