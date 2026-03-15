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
import org.gobziii.serservice.application.service.UserService
import org.gobziii.serservice.presentation.dto.UserCardCatalogResponse
import org.gobziii.serservice.presentation.dto.DeckResponse
import org.gobziii.serservice.presentation.dto.ErrorResponse
import org.gobziii.serservice.presentation.dto.AddFriendRequest
import org.gobziii.serservice.presentation.dto.FriendResponse
import org.gobziii.serservice.presentation.dto.PlayerCardResponse
import org.gobziii.serservice.presentation.dto.PlayerDeckResponse
import org.gobziii.serservice.presentation.dto.PlayerProfileResponse
import org.gobziii.serservice.presentation.dto.PlayerProgressDetailedResponse
import org.gobziii.serservice.presentation.dto.ProfileResponse
import org.gobziii.serservice.presentation.dto.ProgressResponse
import org.gobziii.serservice.presentation.dto.UpdateProfileRequest
import org.gobziii.serservice.presentation.dto.UpsertPlayerDeckRequest
import org.gobziii.serservice.presentation.dto.UpsertDeckRequest
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/v1")
@SecurityRequirement(name = "bearerAuth")
class UserController(
    private val userService: UserService
) {

    @GetMapping("/profile/me")
    @Operation(
        tags = ["Profile"],
        summary = "Получить профиль текущего пользователя",
        description = "Возвращает профиль пользователя из access token. userId берется из Bearer JWT."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Профиль получен", content = [Content(schema = Schema(implementation = ProfileResponse::class))]),
            ApiResponse(responseCode = "401", description = "Отсутствует/невалиден access token", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun getProfile(@Parameter(hidden = true) @RequestAttribute("userId") userId: String): ResponseEntity<ProfileResponse> {
        return ResponseEntity.ok(userService.getProfile(userId))
    }

    @PatchMapping("/profile/me")
    @Operation(
        tags = ["Profile"],
        summary = "Обновить профиль",
        description = "Частичное обновление displayName и/или avatarUrl. Поля можно передавать выборочно."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Профиль обновлен", content = [Content(schema = Schema(implementation = ProfileResponse::class))]),
            ApiResponse(responseCode = "400", description = "Ошибка валидации полей", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "401", description = "Проблема с access token", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun updateProfile(
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String,
        @Parameter(description = "Корреляционный ID запроса", example = "9cdf8930-02b1-4d36-a1c1-8cb68f1059dd")
        @RequestHeader(name = "X-Request-Id", required = false) requestIdHeader: String?,
        @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            description = "Поля профиля для обновления",
            content = [Content(
                schema = Schema(implementation = UpdateProfileRequest::class),
                examples = [ExampleObject(value = "{\"displayName\":\"MakarPro\",\"avatarUrl\":\"https://cdn.example.com/avatar/new.png\"}")]
            )]
        )
        @Valid @RequestBody request: UpdateProfileRequest
    ): ResponseEntity<ProfileResponse> {
        val requestId = requestIdHeader ?: UUID.randomUUID().toString()
        return ResponseEntity.ok(userService.updateProfile(userId, requestId, request))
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

    @GetMapping("/players/{playerId}")
    @Operation(tags = ["Players"], summary = "Получить профиль игрока", description = "Mobile endpoint профиля игрока")
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Профиль игрока", content = [Content(schema = Schema(implementation = PlayerProfileResponse::class))]),
            ApiResponse(responseCode = "401", description = "Проблема с access token", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "403", description = "Нет доступа к чужому профилю", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "404", description = "Игрок не найден", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun getPlayerProfile(
        @PathVariable playerId: String,
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String
    ): ResponseEntity<PlayerProfileResponse> {
        requireSelfAccess(playerId, userId)
        return ResponseEntity.ok(userService.getPlayerProfile(playerId))
    }

    @GetMapping("/players/{playerId}/cards")
    @Operation(tags = ["Cards"], summary = "Получить коллекцию игрока", description = "Возвращает расширенные данные карт для mobile")
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Коллекция игрока", content = [Content(schema = Schema(implementation = PlayerCardResponse::class))]),
            ApiResponse(responseCode = "401", description = "Проблема с access token", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "403", description = "Нет доступа к чужой коллекции", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun getPlayerCards(
        @PathVariable playerId: String,
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String
    ): ResponseEntity<List<PlayerCardResponse>> {
        requireSelfAccess(playerId, userId)
        return ResponseEntity.ok(userService.getPlayerCards(playerId))
    }

    @GetMapping("/players/{playerId}/decks")
    @Operation(tags = ["Decks"], summary = "Получить колоды игрока", description = "Возвращает колоды игрока в mobile-формате")
    fun getPlayerDecks(
        @PathVariable playerId: String,
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String
    ): ResponseEntity<List<PlayerDeckResponse>> {
        requireSelfAccess(playerId, userId)
        return ResponseEntity.ok(userService.getPlayerDecks(playerId))
    }

    @PostMapping("/players/{playerId}/decks")
    @Operation(tags = ["Decks"], summary = "Создать колоду игрока", description = "Mobile endpoint создания колоды. В cardIds можно передавать от 0 до 5 карт.")
    fun createPlayerDeck(
        @PathVariable playerId: String,
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String,
        @RequestHeader(name = "X-Request-Id", required = false) requestIdHeader: String?,
        @Valid @RequestBody request: UpsertPlayerDeckRequest
    ): ResponseEntity<PlayerDeckResponse> {
        requireSelfAccess(playerId, userId)
        val requestId = requestIdHeader ?: UUID.randomUUID().toString()
        return ResponseEntity.ok(userService.createPlayerDeck(playerId, requestId, request))
    }

    @PutMapping("/players/{playerId}/decks/{deckId}")
    @Operation(tags = ["Decks"], summary = "Обновить колоду игрока", description = "Mobile endpoint обновления колоды по numeric deckId. В cardIds можно передавать от 0 до 5 карт.")
    fun updatePlayerDeck(
        @PathVariable playerId: String,
        @PathVariable deckId: Long,
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String,
        @RequestHeader(name = "X-Request-Id", required = false) requestIdHeader: String?,
        @Valid @RequestBody request: UpsertPlayerDeckRequest
    ): ResponseEntity<PlayerDeckResponse> {
        requireSelfAccess(playerId, userId)
        val requestId = requestIdHeader ?: UUID.randomUUID().toString()
        return ResponseEntity.ok(userService.updatePlayerDeck(playerId, deckId, requestId, request))
    }

    @DeleteMapping("/players/{playerId}/decks/{deckId}")
    @Operation(tags = ["Decks"], summary = "Удалить колоду игрока", description = "Mobile endpoint удаления колоды по numeric deckId")
    fun deletePlayerDeck(
        @PathVariable playerId: String,
        @PathVariable deckId: Long,
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String,
        @RequestHeader(name = "X-Request-Id", required = false) requestIdHeader: String?
    ): ResponseEntity<Void> {
        requireSelfAccess(playerId, userId)
        val requestId = requestIdHeader ?: UUID.randomUUID().toString()
        userService.deletePlayerDeck(playerId, deckId, requestId)
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/players/{playerId}/progress")
    @Operation(tags = ["Progress"], summary = "Получить прогресс игрока", description = "Mobile endpoint прогресса и достижений")
    fun getPlayerProgress(
        @PathVariable playerId: String,
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String
    ): ResponseEntity<PlayerProgressDetailedResponse> {
        requireSelfAccess(playerId, userId)
        return ResponseEntity.ok(userService.getPlayerProgress(playerId))
    }

    @GetMapping("/players/{playerId}/friends")
    @Operation(tags = ["Social"], summary = "Получить друзей", description = "Возвращает список друзей игрока")
    fun getFriends(
        @PathVariable playerId: String,
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String
    ): ResponseEntity<List<FriendResponse>> {
        requireSelfAccess(playerId, userId)
        return ResponseEntity.ok(userService.getFriends(playerId))
    }

    @PostMapping("/players/{playerId}/friends")
    @Operation(tags = ["Social"], summary = "Добавить друга", description = "Добавляет друга по username")
    fun addFriend(
        @PathVariable playerId: String,
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String,
        @Valid @RequestBody request: AddFriendRequest
    ): ResponseEntity<FriendResponse> {
        requireSelfAccess(playerId, userId)
        return ResponseEntity.ok(userService.addFriend(playerId, request.username))
    }

    @DeleteMapping("/players/{playerId}/friends/{friendId}")
    @Operation(tags = ["Social"], summary = "Удалить друга", description = "Удаляет друга игрока по numeric friendId")
    fun deleteFriend(
        @PathVariable playerId: String,
        @PathVariable friendId: Long,
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String
    ): ResponseEntity<Void> {
        requireSelfAccess(playerId, userId)
        userService.removeFriend(playerId, friendId)
        return ResponseEntity.noContent().build()
    }

    private fun requireSelfAccess(pathPlayerId: String, authUserId: String) {
        if (pathPlayerId != authUserId) {
            throw org.gobziii.serservice.domain.exception.ForbiddenException("Access denied for playerId=$pathPlayerId")
        }
    }
}

