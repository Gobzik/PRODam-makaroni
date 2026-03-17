package org.gobziii.serservice.presentation.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.Size
import io.swagger.v3.oas.annotations.media.Schema
import org.gobziii.serservice.domain.model.UserStatus
import java.time.Instant

@Schema(description = "Профиль текущего пользователя")
data class ProfileResponse(
    @field:Schema(description = "ID пользователя", example = "7dc8f5da-0e4f-4c80-8773-53de4ad2f8d2")
    val userId: String,
    @field:Schema(description = "Email пользователя", example = "makar@example.com")
    val email: String,
    @field:Schema(description = "Отображаемое имя", example = "Makar")
    val displayName: String,
    @field:Schema(description = "URL аватара", nullable = true, example = "https://cdn.example.com/avatar/7dc8.png")
    val avatarUrl: String?,
    @field:Schema(description = "Текущий статус пользователя")
    val status: UserStatus
)

@Schema(description = "Изменение профиля. Можно передавать одно или оба поля")
data class UpdateProfileRequest(
    @field:Size(min = 2, max = 32)
    @field:Schema(description = "Новое отображаемое имя (2..32 символа)", nullable = true, example = "MakarPro")
    val displayName: String?,
    @field:Schema(description = "Новый URL аватара", nullable = true, example = "https://cdn.example.com/avatar/new.png")
    val avatarUrl: String?
)

@Schema(description = "Колода пользователя")
data class DeckResponse(
    @field:Schema(description = "ID колоды", example = "deck_a6d7b8c9")
    val id: String,
    @field:Schema(description = "Название колоды", example = "Control Deck")
    val name: String,
    @field:Schema(description = "До 5 ID карт в колоде", example = "[\"card_001\",\"card_042\",\"card_128\"]")
    val cardIds: List<String>,
    @field:Schema(description = "Признак активной колоды")
    val isActive: Boolean
)

@Schema(description = "Создание/обновление колоды")
data class UpsertDeckRequest(
    @field:NotBlank
    @field:Size(max = 64)
    @field:Schema(description = "Название колоды (до 64 символов)", example = "Aggro #1")
    val name: String,
    @field:Size(max = 5)
    @field:Schema(description = "Список из 0..5 ID карт", example = "[\"card_001\",\"card_002\"]")
    val cardIds: List<String>
)

@Schema(description = "Карта пользователя в формате каталога")
data class UserCardCatalogResponse(
    @field:Schema(description = "ID карты", example = "CARD_001")
    val id: String,
    @field:Schema(description = "Название карты", example = "City Sprinter")
    val name: String,
    @field:Schema(description = "Редкость", example = "COMMON")
    val rarity: String,
    @field:Schema(description = "Сила сверху", example = "5")
    val topPower: Int,
    @field:Schema(description = "Сила справа", example = "6")
    val rightPower: Int,
    @field:Schema(description = "Сила снизу", example = "3")
    val bottomPower: Int,
    @field:Schema(description = "Сила слева", example = "4")
    val leftPower: Int,
    @field:Schema(description = "URL арта", nullable = true, example = "https://cdn.example.com/cards/card_001.png")
    val artworkUrl: String?
)

@Schema(description = "Запрос на добавление карты в коллекцию")
data class AddUserCardRequest(
    @field:NotBlank
    @field:Size(max = 128)
    @field:Schema(description = "ID карты из каталога", example = "CARD_011")
    val cardId: String
)

@Schema(description = "Результат пополнения коллекции")
data class AddUserCardResponse(
    @field:Schema(description = "ID карты", example = "CARD_011")
    val cardId: String
)

@Schema(description = "Прогресс пользователя")
data class ProgressResponse(
    @field:Schema(description = "Внутренний ID пользователя (UUID)", example = "7dc8f5da-0e4f-4c80-8773-53de4ad2f8d2")
    val userId: String,
    @field:Schema(description = "Имя игрока", example = "Makar")
    val username: String,
    @field:Schema(description = "URL аватара", nullable = true, example = "https://cdn.example.com/avatar/7dc8.png")
    val avatarUrl: String?,
    @field:Schema(description = "Название ранга", example = "Gold")
    val rankTitle: String,
    @field:Schema(description = "MMR/рейтинг", example = "1210")
    val rating: Int,
    @field:Schema(description = "Победы", example = "17")
    val wins: Int,
    @field:Schema(description = "Поражения", example = "9")
    val losses: Int,
    @field:Schema(description = "Win rate в процентах", example = "65.38")
    val winRate: Float,
    @field:Schema(description = "Общее число карт в коллекции", example = "24")
    val totalCards: Int,
    @field:Schema(description = "Игровая валюта", example = "420")
    val coins: Int,
    @field:Schema(description = "Всего сыграно матчей", example = "26")
    val matchesPlayed: Int,
    @field:Schema(description = "Уровень", example = "8")
    val level: Int,
    @field:Schema(description = "Опыт текущего уровня", example = "420")
    val experience: Int,
    @field:Schema(description = "Время последнего обновления прогресса (UTC, ISO-8601)", example = "2026-03-14T19:55:15Z")
    val updatedAt: Instant
)

@Schema(description = "Ответ лидерборда игроков")
data class LeaderboardResponse(
    @field:Schema(description = "Количество записей после фильтрации", example = "128")
    val total: Int,
    @field:Schema(description = "Лимит страницы", example = "20")
    val limit: Int,
    @field:Schema(description = "Смещение страницы", example = "0")
    val offset: Int,
    @field:Schema(description = "Поле сортировки")
    val sortBy: LeaderboardSortBy,
    @field:Schema(description = "Направление сортировки")
    val sortDir: SortDirection,
    @field:Schema(description = "Записи лидерборда")
    val items: List<LeaderboardEntryResponse>
)

@Schema(description = "Запись игрока в лидерборде")
data class LeaderboardEntryResponse(
    @field:Schema(description = "Позиция в выдаче с учетом offset", example = "1")
    val position: Int,
    @field:Schema(description = "Внутренний ID пользователя", example = "7dc8f5da-0e4f-4c80-8773-53de4ad2f8d2")
    val userId: String,
    @field:Schema(description = "Имя игрока", example = "Makar")
    val username: String,
    @field:Schema(description = "URL аватара", nullable = true)
    val avatarUrl: String?,
    @field:Schema(description = "Название ранга", example = "Gold")
    val rankTitle: String,
    @field:Schema(description = "Рейтинг", example = "1210")
    val rating: Int,
    @field:Schema(description = "Победы", example = "17")
    val wins: Int,
    @field:Schema(description = "Поражения", example = "9")
    val losses: Int,
    @field:Schema(description = "Win rate в процентах", example = "65.38")
    val winRate: Float,
    @field:Schema(description = "Количество сыгранных матчей", example = "26")
    val matchesPlayed: Int,
    @field:Schema(description = "Уровень", example = "8")
    val level: Int,
    @field:Schema(description = "Монеты", example = "420")
    val coins: Int,
    @field:Schema(description = "Время обновления прогресса", example = "2026-03-14T19:55:15Z")
    val updatedAt: Instant
)

enum class LeaderboardSortBy {
    RATING,
    WINS,
    LOSSES,
    WIN_RATE,
    MATCHES_PLAYED,
    LEVEL,
    COINS,
    UPDATED_AT
}

enum class SortDirection {
    ASC,
    DESC
}

@Schema(description = "Запись аудита внутреннего API")
data class AuditEventResponse(
    @field:Schema(description = "ID события", example = "audit_34766")
    val id: String,
    @field:Schema(description = "ID инициатора, если доступен", nullable = true, example = "7dc8f5da-0e4f-4c80-8773-53de4ad2f8d2")
    val actorId: String?,
    @field:Schema(description = "Корреляционный request id", example = "9cdf8930-02b1-4d36-a1c1-8cb68f1059dd")
    val requestId: String,
    @field:Schema(description = "Тип события", example = "DECK_UPDATED")
    val eventType: String,
    @field:Schema(description = "JSON payload события в строковом виде", example = "{\"deckId\":\"deck_a6d7b8c9\"}")
    val payloadJson: String,
    @field:Schema(description = "Время создания события (UTC, ISO-8601)", example = "2026-03-14T19:42:00Z")
    val createdAt: Instant
)

@Schema(description = "Профиль игрока для мобильного клиента")
data class PlayerProfileResponse(
    @field:Schema(description = "Стабильный numeric ID игрока", example = "78012001")
    val id: Long,
    @field:Schema(description = "Имя игрока", example = "Makar")
    val username: String,
    @field:Schema(description = "URL аватара", nullable = true, example = "https://cdn.example.com/avatar/7dc8.png")
    val avatarUrl: String?,
    @field:Schema(description = "Числовой ранг", example = "8")
    val rank: Int,
    @field:Schema(description = "Название ранга", example = "Gold")
    val rankTitle: String,
    @field:Schema(description = "Текущий рейтинг", example = "1210")
    val rating: Int,
    @field:Schema(description = "Победы", example = "17")
    val wins: Int,
    @field:Schema(description = "Поражения", example = "9")
    val losses: Int,
    @field:Schema(description = "Win rate в процентах", example = "65.38")
    val winRate: Float,
    @field:Schema(description = "Общее число карт в коллекции", example = "24")
    val totalCards: Int,
    @field:Schema(description = "Игровая валюта", example = "420")
    val coins: Int,
    @field:Schema(description = "Всего сыграно матчей", example = "26")
    val matchesPlayed: Int
)

@Schema(description = "Карточка из коллекции игрока")
data class PlayerCardResponse(
    @field:Schema(description = "ID карты", example = "CARD_001")
    val id: String,
    @field:Schema(description = "Название карты", example = "City Sprinter")
    val name: String,
    @field:Schema(description = "Сила сверху", example = "5")
    val top: Int,
    @field:Schema(description = "Сила снизу", example = "3")
    val bottom: Int,
    @field:Schema(description = "Сила слева", example = "4")
    val left: Int,
    @field:Schema(description = "Сила справа", example = "6")
    val right: Int,
    @field:Schema(description = "Редкость", example = "COMMON")
    val rarity: String,
    @field:Schema(description = "Признак закрытой карты", example = "false")
    val isLocked: Boolean
)

@Schema(description = "Колода игрока для мобильного клиента")
data class PlayerDeckResponse(
    @field:Schema(description = "Стабильный numeric ID колоды", example = "52719022")
    val id: Long,
    @field:Schema(description = "Название колоды", example = "Control Deck")
    val name: String,
    @field:Schema(description = "Карты колоды")
    val cards: List<PlayerCardResponse>
)

@Schema(description = "Запрос на создание/обновление колоды мобильного клиента")
data class UpsertPlayerDeckRequest(
    @field:NotBlank
    @field:Size(max = 64)
    @field:Schema(description = "Название колоды", example = "Aggro #1")
    val name: String,
    @field:Size(max = 5)
    @field:Schema(description = "От 0 до 5 id карт", example = "[\"CARD_001\",\"CARD_002\"]")
    val cardIds: List<String>
)

@Schema(description = "Прогресс игрока")
data class PlayerProgressDetailedResponse(
    @field:Schema(description = "Уровень", example = "7")
    val level: Int,
    @field:Schema(description = "Текущий опыт", example = "340")
    val experience: Int,
    @field:Schema(description = "Опыт до следующего уровня", example = "160")
    val experienceToNext: Int,
    @field:Schema(description = "Всего матчей", example = "26")
    val totalMatches: Int,
    @field:Schema(description = "Win rate в процентах", example = "65.38")
    val winRate: Float,
    @field:Schema(description = "Текущая серия побед", example = "3")
    val currentStreak: Int,
    @field:Schema(description = "Список достижений")
    val achievements: List<AchievementResponse>
)

@Schema(description = "Достижение игрока")
data class AchievementResponse(
    @field:Schema(description = "ID достижения", example = "first_win")
    val id: String,
    @field:Schema(description = "Заголовок", example = "Первая победа")
    val title: String,
    @field:Schema(description = "Описание", example = "Выиграйте первый матч")
    val description: String,
    @field:Schema(description = "Признак выполнения", example = "true")
    val isCompleted: Boolean
)

@Schema(description = "Друг игрока")
data class FriendResponse(
    @field:Schema(description = "Внутренний ID пользователя (UUID)", example = "7dc8f5da-0e4f-4c80-8773-53de4ad2f8d2")
    val userId: String,
    @field:Schema(description = "Ник друга", example = "alex")
    val username: String,
    @field:Schema(description = "URL аватара", nullable = true, example = "https://cdn.example.com/avatar/alex.png")
    val avatarUrl: String?,
    @field:Schema(description = "Статус ONLINE | OFFLINE | IN_GAME", example = "ONLINE")
    val status: String
)

@Schema(description = "Запрос на добавление друга")
data class AddFriendRequest(
    @field:NotBlank
    @field:Size(max = 64)
    @field:Schema(description = "Username друга", example = "alex")
    val username: String
)

@Schema(description = "Входящая заявка в друзья")
data class FriendRequestResponse(
    @field:Schema(description = "Внутренний ID пользователя-инициатора (UUID)", example = "7dc8f5da-0e4f-4c80-8773-53de4ad2f8d2")
    val requesterId: String,
    @field:Schema(description = "Ник пользователя-инициатора", example = "alex")
    val requesterUsername: String,
    @field:Schema(description = "URL аватара", nullable = true, example = "https://cdn.example.com/avatar/alex.png")
    val requesterAvatarUrl: String?,
    @field:Schema(description = "Время создания заявки (UTC, ISO-8601)", example = "2026-03-16T15:22:00Z")
    val requestedAt: Instant
)

@Schema(description = "Профиль друга")
data class FriendProfileResponse(
    @field:Schema(description = "Стабильный numeric ID друга", example = "9900177")
    val id: Long,
    @field:Schema(description = "Внутренний ID пользователя (UUID)", example = "7dc8f5da-0e4f-4c80-8773-53de4ad2f8d2")
    val userId: String,
    @field:Schema(description = "Имя игрока", example = "alex")
    val username: String,
    @field:Schema(description = "URL аватара", nullable = true)
    val avatarUrl: String?,
    @field:Schema(description = "Название ранга", example = "Gold")
    val rankTitle: String,
    @field:Schema(description = "Рейтинг", example = "1240")
    val rating: Int,
    @field:Schema(description = "Победы", example = "20")
    val wins: Int,
    @field:Schema(description = "Поражения", example = "12")
    val losses: Int,
    @field:Schema(description = "Win rate в процентах", example = "62.5")
    val winRate: Float,
    @field:Schema(description = "Всего матчей", example = "32")
    val matchesPlayed: Int
)

@Schema(description = "Внутренний запрос контекста friend-матча")
data class InternalFriendMatchContextRequest(
    @field:NotBlank
    val challengerId: String,
    @field:NotBlank
    val friendId: String
)

@Schema(description = "Внутренний ответ контекста friend-матча")
data class InternalFriendMatchContextResponse(
    val challengerDeckId: String,
    val challengerDeckCards: List<String>,
    val challengerMmr: Int,
    val friendDeckId: String,
    val friendDeckCards: List<String>,
    val friendMmr: Int
)

@Schema(description = "Запись игрока в сезонном лидерборде")
data class SeasonLeaderboardEntry(
    @field:Schema(description = "Позиция в таблице (1-based)", example = "1")
    val position: Int,
    @field:Schema(description = "ID пользователя", example = "7dc8f5da-0e4f-4c80-8773-53de4ad2f8d2")
    val userId: String,
    @field:Schema(description = "Имя игрока", example = "Makar")
    val username: String,
    @field:Schema(description = "URL аватара", nullable = true)
    val avatarUrl: String?,
    @field:Schema(description = "Название ранга", example = "Gold")
    val rankTitle: String,
    @field:Schema(description = "Рейтинг в сезоне", example = "1250")
    val seasonRating: Int,
    @field:Schema(description = "Победы в сезоне", example = "12")
    val seasonWins: Int,
    @field:Schema(description = "Поражения в сезоне", example = "4")
    val seasonLosses: Int
)

@Schema(description = "Данные текущего сезона с таблицей лидеров")
data class CurrentSeasonResponse(
    @field:Schema(description = "ID сезона")
    val seasonId: String,
    @field:Schema(description = "Название сезона", example = "Сезон 1")
    val name: String,
    @field:Schema(description = "Дата начала сезона (UTC, ISO-8601)", example = "2026-03-01T00:00:00Z")
    val startsAt: Instant,
    @field:Schema(description = "Дата окончания сезона (UTC, ISO-8601)", example = "2026-03-31T23:59:59Z")
    val endsAt: Instant,
    @field:Schema(description = "Позиция текущего игрока в сезоне (null — ещё не играл)", nullable = true, example = "15")
    val myPosition: Int?,
    @field:Schema(description = "Рейтинг текущего игрока в сезоне (null — ещё не играл)", nullable = true, example = "1050")
    val mySeasonRating: Int?,
    @field:Schema(description = "Топ игроков сезона")
    val topPlayers: List<SeasonLeaderboardEntry>
)

@Schema(description = "Запрос администратора на создание/обновление активного сезона")
data class AdminUpsertSeasonRequest(
    @field:NotBlank
    @field:Size(max = 128)
    @field:Schema(description = "Название сезона", example = "Сезон 2")
    val name: String,
    @field:Schema(description = "Дата начала сезона (UTC, ISO-8601)", example = "2026-04-01T00:00:00Z")
    val startsAt: Instant,
    @field:Schema(description = "Дата окончания сезона (UTC, ISO-8601)", example = "2026-04-30T23:59:59Z")
    val endsAt: Instant
)

@Schema(description = "Ответ с данными сезона")
data class AdminSeasonResponse(
    @field:Schema(description = "ID сезона")
    val seasonId: String,
    @field:Schema(description = "Название сезона", example = "Сезон 2")
    val name: String,
    @field:Schema(description = "Дата начала (UTC, ISO-8601)", example = "2026-04-01T00:00:00Z")
    val startsAt: Instant,
    @field:Schema(description = "Дата окончания (UTC, ISO-8601)", example = "2026-04-30T23:59:59Z")
    val endsAt: Instant,
    @field:Schema(description = "Является ли сезон активным", example = "true")
    val isActive: Boolean
)

@Schema(description = "Внутренний запрос на синхронизацию прогресса после матча")
data class InternalMatchProgressSyncRequest(
    @field:NotBlank
    @field:Schema(description = "ID матча", example = "match_123")
    val matchId: String,
    @field:NotBlank
    @field:Schema(description = "ID игрока", example = "7dc8f5da-0e4f-4c80-8773-53de4ad2f8d2")
    val playerId: String,
    @field:Schema(description = "Новый рейтинг после матча", example = "1025")
    val newRating: Int,
    @field:Schema(description = "Заработанные монеты", example = "100")
    val coinsEarned: Int,
    @field:Min(0)
    @field:Schema(description = "Прирост побед за матч (0 или 1)", example = "1")
    val winsDelta: Int,
    @field:Min(0)
    @field:Schema(description = "Прирост поражений за матч (0 или 1)", example = "0")
    val lossesDelta: Int
)

