# User Service

`User Service` реализует USERS-контур для игры: регистрация и вход по email, профиль, коллекция карт, колоды, прогресс и аудит.

## Что реализовано

- Email/password auth: `register`, `login`, `refreshToken`
- Хранение долгоживущих данных в PostgreSQL
- API для `profile`, `cards`, `decks`, `progress`
- Social API для друзей
- Internal API для аудита (`/api/v1/internal/audit`)
- Flyway-миграции
- Health endpoint

## Основные эндпоинты

- `POST /api/v1/auth/register`
- `POST /api/v1/auth/login`
- `POST /api/v1/auth/token/refresh`
- `GET /api/v1/profile/me`
- `PATCH /api/v1/profile/me`
- `GET /api/v1/cards`
- `GET /api/v1/decks`
- `POST /api/v1/decks`
- `PUT /api/v1/decks/{deckId}`
- `POST /api/v1/decks/{deckId}/activate`
- `GET /api/v1/progress`
- `GET /api/v1/players/me/friends`
- `POST /api/v1/players/me/friends`
- `DELETE /api/v1/players/me/friends/{friendUserId}`
- `GET /api/v1/players/me/friends/{friendUserId}/profile`
- `GET /api/v1/internal/audit` (требует `X-Internal-Token`)
- `POST /api/v1/internal/social/friend-match-context` (требует `X-Internal-Token`)
- `POST /api/v1/internal/economy/apply` (требует Bearer JWT, idempotent операция монет/карт для авторизованного пользователя)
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
