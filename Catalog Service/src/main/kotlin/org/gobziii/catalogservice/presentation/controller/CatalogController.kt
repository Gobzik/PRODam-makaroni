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
import org.gobziii.catalogservice.domain.model.CardRarity
import org.gobziii.catalogservice.presentation.dto.CardResponse
import org.gobziii.catalogservice.presentation.dto.CreateCardRequest
import org.gobziii.catalogservice.presentation.dto.ErrorResponse
import org.gobziii.catalogservice.presentation.dto.PatchCardRequest
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestAttribute
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestPart
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile

@RestController
@RequestMapping("/api/v1")
@Validated
@Tag(
    name = "Catalog",
    description = """
        Справочник карт для игры Triple Triad.

        **Публичные методы** (без авторизации):
        - `GET /cards` — список всех карт с фильтрацией

        **Остальные методы** (требуют Bearer JWT):
        - `GET /cards/{id}` — одна карта по ID
        - `POST /admin/cards` — добавить новую карту
        - `PATCH /admin/cards/{id}` — изменить параметры карты (балансный патч)
        - `DELETE /admin/cards/{id}` — удалить карту из каталога
    """
)
class CatalogController(
    private val catalogService: CatalogService
) {

    // ─── Admin ────────────────────────────────────────────────────────────────

    @PostMapping("/admin/cards")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
        summary = "Создать карту",
        description = "Добавляет новую карту в каталог. Требует Bearer JWT.",
        security = [SecurityRequirement(name = "bearerAuth")]
    )
    @ApiResponses(
        ApiResponse(responseCode = "201", description = "Карта успешно создана",
            content = [Content(schema = Schema(implementation = CardResponse::class))]),
        ApiResponse(responseCode = "400", description = "Ошибка валидации полей (например: topPower > 10)",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
        ApiResponse(responseCode = "401", description = "Отсутствует или невалиден JWT",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))])
    )
    fun createCard(
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String,
        @Valid @RequestBody request: CreateCardRequest
    ): CardResponse = catalogService.createCard(request)

    @PatchMapping("/admin/cards/{cardId}")
    @Operation(
        summary = "Балансный патч карты",
        description = """
            Изменяет параметры карты. Передавайте **только те поля**, которые нужно обновить — остальные останутся прежними.

            Каждый патч фиксируется в истории версий и логе аудита.
            Требует Bearer JWT.
        """,
        security = [SecurityRequirement(name = "bearerAuth")]
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "Карта обновлена",
            content = [Content(schema = Schema(implementation = CardResponse::class))]),
        ApiResponse(responseCode = "400", description = "Нарушены правила баланса или валидации",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
        ApiResponse(responseCode = "401", description = "Отсутствует или невалиден JWT",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
        ApiResponse(responseCode = "404", description = "Карта не найдена",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))])
    )
    fun patchCard(
        @Parameter(description = "ID карты", required = true, example = "CARD_001")
        @PathVariable cardId: String,
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String,
        @Valid @RequestBody request: PatchCardRequest
    ): CardResponse = catalogService.patchCard(cardId, request)

    @PostMapping("/admin/cards/{cardId}/artwork", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    @Operation(
        summary = "Загрузить изображение карты",
        description = "Загружает/обновляет обложку карты в S3-хранилище. Требует Bearer JWT.",
        security = [SecurityRequirement(name = "bearerAuth")]
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "Изображение карты обновлено",
            content = [Content(schema = Schema(implementation = CardResponse::class))]),
        ApiResponse(responseCode = "400", description = "Невалидный файл или нарушены ограничения",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
        ApiResponse(responseCode = "401", description = "Отсутствует или невалиден JWT",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
        ApiResponse(responseCode = "404", description = "Карта не найдена",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))])
    )
    fun uploadCardArtwork(
        @Parameter(description = "ID карты", required = true, example = "CARD_001")
        @PathVariable cardId: String,
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String,
        @Parameter(description = "Файл изображения (png/jpeg/webp)", required = true)
        @RequestPart("file") file: MultipartFile
    ): CardResponse = catalogService.uploadCardArtwork(cardId, file)

    @DeleteMapping("/admin/cards/{cardId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
        summary = "Удалить карту",
        description = "Удаляет карту из общего каталога. Требует Bearer JWT.",
        security = [SecurityRequirement(name = "bearerAuth")]
    )
    @ApiResponses(
        ApiResponse(responseCode = "204", description = "Карта удалена"),
        ApiResponse(responseCode = "401", description = "Отсутствует или невалиден JWT",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
        ApiResponse(responseCode = "404", description = "Карта не найдена",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))])
    )
    fun deleteCard(
        @Parameter(description = "ID карты", required = true, example = "CARD_001")
        @PathVariable cardId: String,
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String
    ) {
        catalogService.deleteCard(cardId)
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

    @GetMapping("/cards/batch")
    @Operation(
        summary = "Карты по списку ID",
        description = "Возвращает карты по переданному списку идентификаторов. Используется внутренними сервисами для захвата карт в Triple Triad."
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "Список найденных карт (отсутствующие ID пропускаются)",
            content = [Content(array = ArraySchema(schema = Schema(implementation = CardResponse::class)))]),
        ApiResponse(responseCode = "400", description = "Невалидные параметры запроса",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))])
    )
    fun getCardsByIds(
        @Parameter(description = "Список ID карт (до 20)", example = "CARD_001,CARD_002")
        @RequestParam ids: List<String>
    ): List<CardResponse> = catalogService.getCardsByIds(ids)

    @GetMapping("/cards/{cardId}")
    @Operation(
        summary = "Карта по ID",
        description = "Возвращает одну карту по её уникальному идентификатору. Требует Bearer JWT.",
        security = [SecurityRequirement(name = "bearerAuth")]
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "Карта найдена",
            content = [Content(schema = Schema(implementation = CardResponse::class))]),
        ApiResponse(responseCode = "401", description = "Отсутствует или невалиден JWT",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
        ApiResponse(responseCode = "404", description = "Карта с таким ID не существует",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))])
    )
    fun getCardById(
        @Parameter(description = "ID карты", required = true, example = "CARD_001")
        @PathVariable cardId: String
    ): CardResponse = catalogService.getCardById(cardId)
}
