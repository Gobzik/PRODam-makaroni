# Plan: Сезоны и сброс рейтинга

Добавить в `User Service` сезонную модель с настраиваемыми датами, API для экрана сезона и админский API для управления границами. Рейтинг должен быть привязан к активному сезону и автоматически сбрасываться при его завершении. Так мы закроем обе истории: пользователь увидит текущий сезон, топ и свою позицию, а администратор сможет безопасно менять период без ручных SQL-операций.

## Steps

### 1. Миграции БД
Создать новые Flyway-миграции в `User Service/src/main/resources/db/migration`:

- **`V13__create_seasons.sql`** — таблица `season`:
  - `id` (UUID PK)
  - `name` (VARCHAR, например "Сезон 1")
  - `starts_at` (TIMESTAMPTZ NOT NULL)
  - `ends_at` (TIMESTAMPTZ NOT NULL)
  - `is_active` (BOOLEAN NOT NULL DEFAULT false) — только один сезон активен в каждый момент
  - `created_at`, `updated_at`
  - ограничение: `ends_at > starts_at`

- **`V14__create_player_season_stats.sql`** — таблица `player_season_stats`:
  - `id` (UUID PK)
  - `season_id` (FK → season)
  - `user_id` (FK → player_progress)
  - `season_rating` (INT NOT NULL DEFAULT 1000) — рейтинг в пределах сезона
  - `season_wins` (INT NOT NULL DEFAULT 0)
  - `season_losses` (INT NOT NULL DEFAULT 0)
  - `season_matches_played` (INT NOT NULL DEFAULT 0)
  - `updated_at`
  - UNIQUE (`season_id`, `user_id`)

  Смысл: при сбросе сезона lifetime-поля (`rating`, `wins`, `losses`, `matchesPlayed`) в `player_progress` **не трогаются** — сохраняется вся история. Сезонный рейтинг живёт в `player_season_stats`. Новый сезон создаёт чистые строки с rating=1000.

### 2. Persistence-слой

Файлы в `User Service/src/main/kotlin/org/gobziii/serservice/infrastructure/persistence/`:

**Новые entity:**
- `entity/SeasonEntity.kt` — маппинг таблицы `season`
- `entity/PlayerSeasonStatsEntity.kt` — маппинг таблицы `player_season_stats`

**Новые репозитории:**
- `repository/SeasonJpaRepository.kt` — метод `findByIsActiveTrue(): SeasonEntity?`
- `repository/PlayerSeasonStatsJpaRepository.kt` — методы:
  - `findBySeasonIdAndUserId(seasonId: String, userId: String): PlayerSeasonStatsEntity?`
  - `findBySeasonIdOrderBySeasonRatingDesc(seasonId: String): List<PlayerSeasonStatsEntity>`

### 3. DTO и публичный API

**В `UserDto.kt`** добавить:

```kotlin
data class CurrentSeasonResponse(
    val seasonId: String,
    val name: String,
    val startsAt: Instant,
    val endsAt: Instant,
    val myPosition: Int?,          // null если пользователь ещё не играл в этом сезоне
    val mySeasonRating: Int?,
    val topPlayers: List<SeasonLeaderboardEntry>
)

data class SeasonLeaderboardEntry(
    val position: Int,
    val userId: String,
    val username: String,
    val avatarUrl: String?,
    val rankTitle: String,
    val seasonRating: Int,
    val seasonWins: Int,
    val seasonLosses: Int
)

data class AdminUpsertSeasonRequest(
    @NotBlank val name: String,
    val startsAt: Instant,
    val endsAt: Instant   // должен быть > startsAt
)

data class AdminSeasonResponse(
    val seasonId: String,
    val name: String,
    val startsAt: Instant,
    val endsAt: Instant,
    val isActive: Boolean
)
```

**В `UserController.kt`** добавить:

```
GET /api/v1/season/current
  — требует Bearer JWT (для определения myPosition)
  — возвращает CurrentSeasonResponse
  — если активного сезона нет → 404 с понятным сообщением
  — topPlayers: топ-50 по seasonRating DESC (лимит настраиваемый через @RequestParam)
```

### 4. Бизнес-логика в UserService

**Новый метод `getCurrentSeason(userId: String): CurrentSeasonResponse`:**
1. Найти активный сезон через `seasonRepository.findByIsActiveTrue()` → иначе `NotFoundException`.
2. Загрузить `player_season_stats` для текущего сезона, отсортировать по `season_rating DESC`.
3. Вычислить `myPosition`: найти позицию `userId` в отсортированном списке (1-based), null если записи нет.
4. Обогатить displayName/avatarUrl через join с `UserJpaRepository`.
5. Вернуть `CurrentSeasonResponse`.

**Обновить `applyMatchProgressSync`:**
- После обновления `player_progress` также обновить (или создать) строку в `player_season_stats` для активного сезона:
  - `season_rating = newRating` (или взять отдельный seasonRatingDelta, если в будущем добавится)
  - `season_wins += winsDelta`, `season_losses += lossesDelta`, `season_matches_played += 1`
- Если активного сезона нет — пропустить обновление `player_season_stats` (graceful degradation).

**Новый метод `rolloverSeason(newSeason: SeasonEntity)`:**
- Деактивировать текущий активный сезон (`isActive = false`).
- Активировать новый сезон (`isActive = true`).
- `player_progress.rating` **не трогать** — lifetime рейтинг сохраняется.
- Записать в аудит событие `SEASON_ROLLOVER`.

### 5. Админский API

**Новый контроллер `AdminSeasonController.kt`** рядом с `AuditController.kt`:

```
PUT /api/v1/admin/season
  — защита: X-Internal-Token (аналогично AuditController — через authProperties.internalAuditToken)
  — принимает AdminUpsertSeasonRequest
  — валидация: endsAt > startsAt, endsAt > Instant.now()
  — если активного сезона нет — создать и активировать новый
  — если активный сезон есть — обновить его границы (name, startsAt, endsAt) или сделать rollover
  — логика rollover: если новый endsAt < now() — автоматически завершить сезон (isActive = false) и создать следующий
  — возвращает AdminSeasonResponse
```

**Защита доступа** — через `X-Internal-Token` (аналогично уже существующему паттерну в `AuditController` и `UserController`). Не требует изменений в AuthFilter — endpoint начинается с `/api/v1/admin/` и AuthFilter уже пропускает `/api/v1/internal/`, но `/api/v1/admin/` требует JWT. Поэтому AdminSeasonController дополнительно проверяет `X-Admin-Token` (добавить в `AuthProperties`) или переиспользует `internalAuditToken`.

Обновить `AuthFilter.shouldNotFilter()`, чтобы путь `/api/v1/admin/season` требовал JWT **и** дополнительную проверку токена внутри контроллера.

### 6. Тесты

**Обновить `UserServiceLeaderboardTest`:**
- Тесты для `getCurrentSeason`: активный сезон, пустой сезон (нет записей), myPosition = null если игрок не играл.

**Новый `UserServiceSeasonTest`:**
- `rolloverSeason` деактивирует старый и активирует новый.
- `applyMatchProgressSync` обновляет `player_season_stats` при наличии активного сезона.
- `applyMatchProgressSync` gracefully пропускает season-обновление если сезона нет.

**Обновить конструктор `UserService` в тестах** — добавить `seasonRepository` и `playerSeasonStatsRepository` в `createService(...)`.

### 7. Конфигурация

В `application.yaml` добавить (опционально):
```yaml
users:
  season:
    leaderboard-top-size: 50   # топ по умолчанию для GET /season/current
    admin-token: ${USERS_ADMIN_TOKEN:local-admin-token}
```

Добавить в `AuthProperties`:
```kotlin
val adminToken: String = "local-admin-token"
```

В `AppConfig` зарегистрировать через `@EnableConfigurationProperties` если появится отдельный `SeasonProperties`.

---

## Further Considerations

1. **Что именно сбрасываем в конце сезона?**
   - **Выбранный вариант: C** — сброс в отдельные сезонные поля без трогания lifetime.
   - Lifetime `rating/wins/losses/matchesPlayed` в `player_progress` остаются нетронутыми.
   - `player_season_stats` создаётся заново (rating=1000, wins=0, losses=0) для каждого нового сезона.

2. **Как ограничить админ-доступ?**
   - **Выбранный вариант: B** — отдельный internal/admin-token в заголовке `X-Admin-Token`.
   - Добавить `adminToken` в `AuthProperties`, передавать через env `USERS_ADMIN_TOKEN`.
   - Не требует изменения JWT, AuthFilter или схемы ролей.

3. **Нужна ли история сезонов в API?**
   - **Выбранный вариант: A** — только текущий сезон в публичном API.
   - Данные прошлых сезонов остаются в БД (в `player_season_stats`) для будущего расширения.
   - Задел: добавить `GET /api/v1/seasons/{seasonId}` в следующей итерации.

