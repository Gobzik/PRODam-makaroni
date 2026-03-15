package org.gobziii.catalogservice.presentation.controller

import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.ArraySchema
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import org.gobziii.catalogservice.application.service.CatalogService
import org.gobziii.catalogservice.config.CatalogProperties
import org.gobziii.catalogservice.domain.model.CardRarity
import org.gobziii.catalogservice.presentation.dto.CardResponse
import org.gobziii.catalogservice.presentation.dto.CreateCardRequest
import org.gobziii.catalogservice.presentation.dto.ErrorResponse
import org.gobziii.catalogservice.presentation.dto.PatchCardRequest
import org.gobziii.catalogservice.presentation.exception.ForbiddenException
import org.springframework.http.HttpStatus
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1")
@Validated
@Tag(
    name = "Catalog",
    description = """
        Справочник карт для игры Triple Triad.

        **Публичные методы** (без авторизации):
        - `GET /cards` — список всех карт с фильтрацией
        - `GET /cards/{id}` — одна карта по ID

        **Admin-методы** (требуют заголовок `X-Internal-Token`):
        - `POST /admin/cards` — добавить новую карту
        - `PATCH /admin/cards/{id}` — изменить параметры карты (балансный патч)
    """
)
class CatalogController(
    private val catalogService: CatalogService,
    private val catalogProperties: CatalogProperties
) {

    // ─── Admin ────────────────────────────────────────────────────────────────

    @PostMapping("/admin/cards")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
        summary = "Создать карту",
        description = "Добавляет новую карту в каталог. Требует внутренний токен в заголовке `X-Internal-Token`.",
        security = [SecurityRequirement(name = "internalToken")]
    )
    @ApiResponses(
        ApiResponse(responseCode = "201", description = "Карта успешно создана",
            content = [Content(schema = Schema(implementation = CardResponse::class))]),
        ApiResponse(responseCode = "400", description = "Ошибка валидации полей (например: topPower > 10)",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
        ApiResponse(responseCode = "403", description = "Неверный X-Internal-Token",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))])
    )
    fun createCard(
        @Parameter(description = "Внутренний токен доступа", required = true, example = "catalog-internal-token")
        @RequestHeader("X-Internal-Token") token: String,
        @Valid @RequestBody request: CreateCardRequest
    ): CardResponse {
        if (token != catalogProperties.admin.internalToken) throw ForbiddenException("Invalid internal token")
        return catalogService.createCard(request)
    }

    @PatchMapping("/admin/cards/{cardId}")
    @Operation(
        summary = "Балансный патч карты",
        description = """
            Изменяет параметры карты. Передавайте **только те поля**, которые нужно обновить — остальные останутся прежними.

            Каждый патч фиксируется в истории версий и логе аудита.
            Требует заголовок `X-Internal-Token`.
        """,
        security = [SecurityRequirement(name = "internalToken")]
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "Карта обновлена",
            content = [Content(schema = Schema(implementation = CardResponse::class))]),
        ApiResponse(responseCode = "400", description = "Нарушены правила баланса или валидации",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
        ApiResponse(responseCode = "403", description = "Неверный X-Internal-Token",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
        ApiResponse(responseCode = "404", description = "Карта не найдена",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))])
    )
    fun patchCard(
        @Parameter(description = "ID карты", required = true, example = "CARD_001")
        @PathVariable cardId: String,
        @Parameter(description = "Внутренний токен доступа", required = true, example = "catalog-internal-token")
        @RequestHeader("X-Internal-Token") token: String,
        @Valid @RequestBody request: PatchCardRequest
    ): CardResponse {
        if (token != catalogProperties.admin.internalToken) throw ForbiddenException("Invalid internal token")
        return catalogService.patchCard(cardId, request)
    }

    // ─── Public ───────────────────────────────────────────────────────────────

    @GetMapping("/cards")
    @Operation(
        summary = "Список карт",
        description = """
            Возвращает все карты каталога. Поддерживает фильтрацию и пагинацию.

            - **rarity** — фильтр по редкости: `COMMON`, `RARE`, `EPIC`, `LEGENDARY`
            - **query** — поиск по названию карты (частичное совпадение, регистр не важен)
            - **limit / offset** — пагинация
        """
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "Список карт (может быть пустым)",
            content = [Content(array = ArraySchema(schema = Schema(implementation = CardResponse::class)))]),
        ApiResponse(responseCode = "400", description = "Невалидные параметры запроса",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))])
    )
    fun getCards(
        @Parameter(description = "Фильтр по редкости", example = "COMMON")
        @RequestParam(required = false) rarity: CardRarity?,
        @Parameter(description = "Поиск по названию карты", example = "sprinter")
        @RequestParam(required = false) query: String?,
        @Parameter(description = "Количество карт на странице (1–100)", example = "50")
        @RequestParam(defaultValue = "50") @Min(1) @Max(100) limit: Int,
        @Parameter(description = "Смещение (для пагинации)", example = "0")
        @RequestParam(defaultValue = "0") @Min(0) offset: Int
    ): List<CardResponse> = catalogService.listCards(rarity, query, limit, offset)

    @GetMapping("/cards/{cardId}")
    @Operation(
        summary = "Карта по ID",
        description = "Возвращает одну карту по её уникальному идентификатору."
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "Карта найдена",
            content = [Content(schema = Schema(implementation = CardResponse::class))]),
        ApiResponse(responseCode = "404", description = "Карта с таким ID не существует",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))])
    )
    fun getCardById(
        @Parameter(description = "ID карты", required = true, example = "CARD_001")
        @PathVariable cardId: String
    ): CardResponse = catalogService.getCardById(cardId)
}
