package org.gobziii.serservice.presentation.controller

import jakarta.validation.Valid
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import org.gobziii.serservice.application.service.SeasonService
import org.gobziii.serservice.application.service.UserService
import org.gobziii.serservice.config.AuthProperties
import org.gobziii.serservice.domain.exception.UnauthorizedException
import org.gobziii.serservice.presentation.dto.CurrentSeasonResponse
import org.gobziii.serservice.presentation.dto.UserCardCatalogResponse
import org.gobziii.serservice.presentation.dto.AddUserCardRequest
import org.gobziii.serservice.presentation.dto.AddUserCardResponse
import org.gobziii.serservice.presentation.dto.DeckResponse
import org.gobziii.serservice.presentation.dto.ErrorResponse
import org.gobziii.serservice.presentation.dto.AddFriendRequest
import org.gobziii.serservice.presentation.dto.FriendResponse
import org.gobziii.serservice.presentation.dto.FriendRequestResponse
import org.gobziii.serservice.presentation.dto.FriendProfileResponse
import org.gobziii.serservice.presentation.dto.InternalFriendMatchContextRequest
import org.gobziii.serservice.presentation.dto.InternalFriendMatchContextResponse
import org.gobziii.serservice.presentation.dto.InternalMatchProgressSyncRequest
import org.gobziii.serservice.presentation.dto.LeaderboardResponse
import org.gobziii.serservice.presentation.dto.ProgressResponse
import org.gobziii.serservice.presentation.dto.UpsertDeckRequest
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/v1")
@SecurityRequirement(name = "bearerAuth")
class UserController(
    private val userService: UserService,
    private val seasonService: SeasonService,
    private val authProperties: AuthProperties
) {

    @DeleteMapping("/users/me")
    @Operation(
        tags = ["Users"],
        summary = "Удалить текущего пользователя",
        description = "Удаляет аккаунт текущего пользователя и связанные данные.",
        security = [SecurityRequirement(name = "bearerAuth")]
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "204", description = "Пользователь удален"),
            ApiResponse(responseCode = "401", description = "Проблема с access token", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "404", description = "Пользователь не найден", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun deleteCurrentUser(
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String,
        @Parameter(description = "Корреляционный ID запроса", example = "9cdf8930-02b1-4d36-a1c1-8cb68f1059dd")
        @RequestHeader(name = "X-Request-Id", required = false) requestIdHeader: String?
    ): ResponseEntity<Void> {
        val requestId = requestIdHeader ?: UUID.randomUUID().toString()
        userService.deleteCurrentUser(userId, requestId)
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/cards")
    @Operation(
        tags = ["Cards"],
        summary = "Получить коллекцию карт пользователя",
        description = "Возвращает карты пользователя в формате каталога (id, name, rarity, power, artworkUrl)."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Коллекция получена", content = [Content(schema = Schema(implementation = UserCardCatalogResponse::class))]),
            ApiResponse(responseCode = "401", description = "Проблема с access token", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun getCards(@Parameter(hidden = true) @RequestAttribute("userId") userId: String): ResponseEntity<List<UserCardCatalogResponse>> {
        return ResponseEntity.ok(userService.getCards(userId))
    }

    @PostMapping("/cards")
    @Operation(
        tags = ["Cards"],
        summary = "Добавить карту в коллекцию",
        description = "Добавляет карту текущему пользователю. Перед добавлением сервис проверяет, что карта существует в общем каталоге."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Карта добавлена", content = [Content(schema = Schema(implementation = AddUserCardResponse::class))]),
            ApiResponse(responseCode = "400", description = "Ошибка валидации/карта не существует", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "401", description = "Проблема с access token", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "503", description = "Каталог временно недоступен", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun addCardToCollection(
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String,
        @Parameter(description = "Корреляционный ID запроса", example = "9cdf8930-02b1-4d36-a1c1-8cb68f1059dd")
        @RequestHeader(name = "X-Request-Id", required = false) requestIdHeader: String?,
        @Valid @RequestBody request: AddUserCardRequest
    ): ResponseEntity<AddUserCardResponse> {
        val requestId = requestIdHeader ?: UUID.randomUUID().toString()
        return ResponseEntity.ok(userService.addCardToCollection(userId, requestId, request.cardId))
    }

    @GetMapping("/progress")
    @Operation(
        tags = ["Progress"],
        summary = "Получить прогресс пользователя",
        description = "Возвращает рейтинг, уровень, опыт и timestamp последнего обновления."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Прогресс получен", content = [Content(schema = Schema(implementation = ProgressResponse::class))]),
            ApiResponse(responseCode = "401", description = "Проблема с access token", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun getProgress(@Parameter(hidden = true) @RequestAttribute("userId") userId: String): ResponseEntity<ProgressResponse> {
        return ResponseEntity.ok(userService.getProgress(userId))
    }

    @GetMapping("/season/current")
    @Operation(
        tags = ["Season"],
        summary = "Текущий сезон и рейтинг",
        description = "Возвращает данные активного сезона: дату окончания, позицию и рейтинг текущего игрока, топ-N игроков."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Данные сезона получены", content = [Content(schema = Schema(implementation = CurrentSeasonResponse::class))]),
            ApiResponse(responseCode = "401", description = "Проблема с access token", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "404", description = "Активный сезон не найден", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun getCurrentSeason(
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String,
        @Parameter(description = "Размер топ-листа (1..200)", example = "50")
        @RequestParam(defaultValue = "50") topSize: Int
    ): ResponseEntity<CurrentSeasonResponse> {
        return ResponseEntity.ok(seasonService.getCurrentSeason(userId, topSize))
    }

    @GetMapping("/players/leaderboard")
    @Operation(
        tags = ["Players"],
        summary = "Лидерборд игроков",
        description = "Возвращает рейтинг игроков с фильтрацией и сортировкой по выбранному признаку"
    )
    fun getLeaderboard(
        @RequestParam(required = false) username: String?,
        @RequestParam(required = false) minRating: Int?,
        @RequestParam(required = false) maxRating: Int?,
        @RequestParam(required = false) minWins: Int?,
        @RequestParam(required = false) maxWins: Int?,
        @RequestParam(required = false) minLevel: Int?,
        @RequestParam(required = false) maxLevel: Int?,
        @RequestParam(defaultValue = "rating") sortBy: String,
        @RequestParam(defaultValue = "desc") sortDir: String,
        @RequestParam(defaultValue = "50") limit: Int,
        @RequestParam(defaultValue = "0") offset: Int
    ): ResponseEntity<LeaderboardResponse> {
        return ResponseEntity.ok(
            userService.getLeaderboard(
                username,
                minRating,
                maxRating,
                minWins,
                maxWins,
                minLevel,
                maxLevel,
                sortBy,
                sortDir,
                limit,
                offset
            )
        )
    }

    @PostMapping("/internal/progress/match-result")
    @Operation(
        tags = ["Internal"],
        summary = "Синхронизировать прогресс после матча",
        description = "Внутренний endpoint для Match Service"
    )
    fun syncProgressAfterMatch(
        @RequestHeader(name = "X-Internal-Token", required = false) internalToken: String?,
        @Valid @RequestBody request: InternalMatchProgressSyncRequest
    ): ResponseEntity<Void> {
        if (internalToken != authProperties.internalAuditToken) {
            throw UnauthorizedException("Invalid internal token")
        }
        userService.applyMatchProgressSync(request)
        return ResponseEntity.noContent().build()
    }

    @PostMapping("/internal/social/friend-match-context")
    @Operation(
        tags = ["Internal"],
        summary = "Получить контекст friend-матча",
        description = "Внутренний endpoint для Match Service"
    )
    fun getInternalFriendMatchContext(
        @RequestHeader(name = "X-Internal-Token", required = false) internalToken: String?,
        @Valid @RequestBody request: InternalFriendMatchContextRequest
    ): ResponseEntity<InternalFriendMatchContextResponse> {
        if (internalToken != authProperties.internalAuditToken) {
            throw UnauthorizedException("Invalid internal token")
        }
        return ResponseEntity.ok(userService.buildInternalFriendMatchContext(request.challengerId, request.friendId))
    }

    @GetMapping("/decks")
    @Operation(
        tags = ["Decks"],
        summary = "Получить список колод",
        description = "Возвращает все колоды пользователя и флаг active для текущей боевой колоды."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Список колод получен", content = [Content(schema = Schema(implementation = DeckResponse::class))]),
            ApiResponse(responseCode = "401", description = "Проблема с access token", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun getDecks(@Parameter(hidden = true) @RequestAttribute("userId") userId: String): ResponseEntity<List<DeckResponse>> {
        return ResponseEntity.ok(userService.getDecks(userId))
    }

    @PostMapping("/decks")
    @Operation(
        tags = ["Decks"],
        summary = "Создать колоду",
        description = "Создает новую колоду. Ограничения валидации: name не пустое, cardIds содержит от 0 до 5 элементов, чтобы колоду можно было собирать поэтапно."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Колода создана", content = [Content(schema = Schema(implementation = DeckResponse::class))]),
            ApiResponse(responseCode = "400", description = "Ошибка валидации тела запроса", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "401", description = "Проблема с access token", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun createDeck(
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String,
        @Parameter(description = "Корреляционный ID запроса", example = "9cdf8930-02b1-4d36-a1c1-8cb68f1059dd")
        @RequestHeader(name = "X-Request-Id", required = false) requestIdHeader: String?,
        @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            description = "Параметры создаваемой колоды",
            content = [Content(
                schema = Schema(implementation = UpsertDeckRequest::class),
                examples = [ExampleObject(value = "{\"name\":\"Aggro #1\",\"cardIds\":[\"card_001\",\"card_002\",\"card_003\",\"card_004\",\"card_005\"]}")]
            )]
        )
        @Valid @RequestBody request: UpsertDeckRequest
    ): ResponseEntity<DeckResponse> {
        val requestId = requestIdHeader ?: UUID.randomUUID().toString()
        return ResponseEntity.ok(userService.createDeck(userId, requestId, request))
    }

    @PutMapping("/decks/{deckId}")
    @Operation(
        tags = ["Decks"],
        summary = "Обновить колоду",
        description = "Полностью перезаписывает имя и набор карт колоды по deckId. В cardIds можно передавать от 0 до 5 карт."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Колода обновлена", content = [Content(schema = Schema(implementation = DeckResponse::class))]),
            ApiResponse(responseCode = "400", description = "Ошибка валидации тела запроса", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "401", description = "Проблема с access token", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "404", description = "Колода не найдена", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun updateDeck(
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String,
        @Parameter(description = "ID колоды", example = "deck_a6d7b8c9")
        @PathVariable deckId: String,
        @Parameter(description = "Корреляционный ID запроса", example = "9cdf8930-02b1-4d36-a1c1-8cb68f1059dd")
        @RequestHeader(name = "X-Request-Id", required = false) requestIdHeader: String?,
        @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            description = "Новые параметры колоды",
            content = [Content(
                schema = Schema(implementation = UpsertDeckRequest::class),
                examples = [ExampleObject(value = "{\"name\":\"Control Deck\",\"cardIds\":[\"card_111\",\"card_222\",\"card_333\",\"card_444\",\"card_555\"]}")]
            )]
        )
        @Valid @RequestBody request: UpsertDeckRequest
    ): ResponseEntity<DeckResponse> {
        val requestId = requestIdHeader ?: UUID.randomUUID().toString()
        return ResponseEntity.ok(userService.updateDeck(userId, deckId, requestId, request))
    }

    @PostMapping("/decks/{deckId}/activate")
    @Operation(
        tags = ["Decks"],
        summary = "Активировать колоду",
        description = "Переключает активную колоду пользователя на указанную. У пользователя может быть только одна активная колода."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Колода активирована", content = [Content(schema = Schema(implementation = DeckResponse::class))]),
            ApiResponse(responseCode = "401", description = "Проблема с access token", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "404", description = "Колода не найдена", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun activateDeck(
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String,
        @Parameter(description = "ID колоды для активации", example = "deck_a6d7b8c9")
        @PathVariable deckId: String,
        @Parameter(description = "Корреляционный ID запроса", example = "9cdf8930-02b1-4d36-a1c1-8cb68f1059dd")
        @RequestHeader(name = "X-Request-Id", required = false) requestIdHeader: String?
    ): ResponseEntity<DeckResponse> {
        val requestId = requestIdHeader ?: UUID.randomUUID().toString()
        return ResponseEntity.ok(userService.activateDeck(userId, deckId, requestId))
    }

    @DeleteMapping("/decks/{deckId}")
    @Operation(tags = ["Decks"], summary = "Удалить колоду", description = "Удаляет колоду пользователя по internal deckId")
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "204", description = "Колода удалена"),
            ApiResponse(responseCode = "401", description = "Проблема с access token", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "404", description = "Колода не найдена", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun deleteDeck(
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String,
        @PathVariable deckId: String,
        @RequestHeader(name = "X-Request-Id", required = false) requestIdHeader: String?
    ): ResponseEntity<Void> {
        val requestId = requestIdHeader ?: UUID.randomUUID().toString()
        userService.deleteDeck(userId, deckId, requestId)
        return ResponseEntity.noContent().build()
    }


    @GetMapping("/players/me/friends")
    @Operation(tags = ["Social"], summary = "Получить друзей", description = "Возвращает список друзей текущего игрока")
    fun getFriends(
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String
    ): ResponseEntity<List<FriendResponse>> {
        return ResponseEntity.ok(userService.getFriends(userId))
    }

    @PostMapping("/players/me/friends")
    @Operation(tags = ["Social"], summary = "Отправить заявку в друзья", description = "Создает заявку в друзья по username для текущего игрока")
    fun addFriend(
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String,
        @Valid @RequestBody request: AddFriendRequest
    ): ResponseEntity<FriendRequestResponse> {
        return ResponseEntity.ok(userService.addFriend(userId, request.username))
    }

    @GetMapping("/players/me/friend-requests/incoming")
    @Operation(tags = ["Social"], summary = "Посмотреть входящие заявки", description = "Возвращает список входящих заявок в друзья для текущего игрока")
    fun getIncomingFriendRequests(
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String
    ): ResponseEntity<List<FriendRequestResponse>> {
        return ResponseEntity.ok(userService.getIncomingFriendRequests(userId))
    }

    @PostMapping("/players/me/friend-requests/{requesterId}/accept")
    @Operation(tags = ["Social"], summary = "Принять заявку в друзья", description = "Подтверждает входящую заявку в друзья от requesterId")
    fun acceptFriendRequest(
        @PathVariable requesterId: String,
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String
    ): ResponseEntity<FriendResponse> {
        return ResponseEntity.ok(userService.acceptFriendRequest(userId, requesterId))
    }

    @DeleteMapping("/players/me/friends/{friendId}")
    @Operation(tags = ["Social"], summary = "Удалить друга", description = "Удаляет друга текущего игрока по userId друга")
    fun deleteFriend(
        @PathVariable friendId: String,
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String
    ): ResponseEntity<Void> {
        userService.removeFriend(userId, friendId)
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/players/me/friends/{friendId}/profile")
    @Operation(tags = ["Social"], summary = "Профиль друга", description = "Возвращает профиль игрока только если он в друзьях")
    fun getFriendProfile(
        @PathVariable friendId: String,
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String
    ): ResponseEntity<FriendProfileResponse> {
        return ResponseEntity.ok(userService.getFriendProfile(userId, friendId))
    }
}

