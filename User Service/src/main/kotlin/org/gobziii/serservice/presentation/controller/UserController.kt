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
import io.swagger.v3.oas.annotations.tags.Tag
import org.gobziii.serservice.application.service.UserService
import org.gobziii.serservice.presentation.dto.CardOwnershipResponse
import org.gobziii.serservice.presentation.dto.DeckResponse
import org.gobziii.serservice.presentation.dto.ErrorResponse
import org.gobziii.serservice.presentation.dto.ProfileResponse
import org.gobziii.serservice.presentation.dto.ProgressResponse
import org.gobziii.serservice.presentation.dto.UpdateProfileRequest
import org.gobziii.serservice.presentation.dto.UpsertDeckRequest
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/v1")
@Tag(name = "User", description = "Профиль, коллекция карт, прогресс и колоды")
@SecurityRequirement(name = "bearerAuth")
class UserController(
    private val userService: UserService
) {

    @GetMapping("/profile/me")
    @Operation(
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
        summary = "Получить коллекцию карт пользователя",
        description = "Возвращает список карт и количество копий по каждой карте."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Коллекция получена", content = [Content(schema = Schema(implementation = CardOwnershipResponse::class))]),
            ApiResponse(responseCode = "401", description = "Проблема с access token", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun getCards(@Parameter(hidden = true) @RequestAttribute("userId") userId: String): ResponseEntity<List<CardOwnershipResponse>> {
        return ResponseEntity.ok(userService.getCards(userId))
    }

    @GetMapping("/progress")
    @Operation(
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
        summary = "Создать колоду",
        description = "Создает новую колоду из 5 карт. Ограничения валидации: name не пустое, cardIds содержит ровно 5 элементов."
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
        summary = "Обновить колоду",
        description = "Полностью перезаписывает имя и набор карт колоды по deckId."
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
}

