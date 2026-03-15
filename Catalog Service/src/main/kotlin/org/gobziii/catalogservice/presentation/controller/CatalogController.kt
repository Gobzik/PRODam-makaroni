package org.gobziii.catalogservice.presentation.controller

import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import org.gobziii.catalogservice.application.service.CatalogService
import org.gobziii.catalogservice.config.CatalogProperties
import org.gobziii.catalogservice.domain.model.CardRarity
import org.gobziii.catalogservice.domain.model.CardStatus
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
@Tag(name = "Catalog", description = "Операции каталога карт")
class CatalogController(
    private val catalogService: CatalogService,
    private val catalogProperties: CatalogProperties
) {
    @PostMapping("/admin/cards")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
        summary = "Создание карты (admin)",
        description = "Внутренний endpoint для добавления новой карточки в каталог",
        security = [SecurityRequirement(name = "internalToken")]
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "201", description = "Карта создана", content = [Content(schema = Schema(implementation = CardResponse::class))]),
            ApiResponse(responseCode = "400", description = "Ошибка валидации", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "403", description = "Неверный internal token", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun createCard(
        @Parameter(description = "Внутренний токен", required = true)
        @RequestHeader("X-Internal-Token") token: String,
        @Valid @RequestBody request: CreateCardRequest
    ): CardResponse {
        if (token != catalogProperties.admin.internalToken) {
            throw ForbiddenException("Invalid internal token")
        }
        return catalogService.createCard(request)
    }

    @GetMapping("/cards")
    @Operation(summary = "Список карт", description = "Возвращает список карт каталога с фильтрами и пагинацией")
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Список карт", content = [Content(schema = Schema(implementation = CardResponse::class))]),
            ApiResponse(responseCode = "400", description = "Невалидные параметры фильтра")
        ]
    )
    fun getCards(
        @Parameter(description = "Фильтр по редкости", example = "COMMON")
        @RequestParam(required = false) rarity: CardRarity?,
        @Parameter(description = "Фильтр по статусу", example = "ACTIVE")
        @RequestParam(required = false) status: CardStatus?,
        @Parameter(description = "Поиск по id/name/code", example = "sprinter")
        @RequestParam(required = false) query: String?,
        @Parameter(description = "Лимит выборки", example = "50")
        @RequestParam(defaultValue = "50") @Min(1) @Max(100) limit: Int,
        @Parameter(description = "Смещение", example = "0")
        @RequestParam(defaultValue = "0") @Min(0) offset: Int
    ): List<CardResponse> {
        return catalogService.listCards(rarity, status, query, limit, offset)
    }

    @GetMapping("/cards/{cardId}")
    @Operation(summary = "Карта по id", description = "Возвращает полную карточку из каталога")
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Карта найдена", content = [Content(schema = Schema(implementation = CardResponse::class))]),
            ApiResponse(responseCode = "404", description = "Карта не найдена", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun getCardById(@PathVariable cardId: String): CardResponse {
        return catalogService.getCardById(cardId)
    }

    @PatchMapping("/admin/cards/{cardId}")
    @Operation(
        summary = "Патч карты (admin)",
        description = "Внутренний endpoint для балансных правок и фиксации версии",
        security = [SecurityRequirement(name = "internalToken")]
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Карта обновлена", content = [Content(schema = Schema(implementation = CardResponse::class))]),
            ApiResponse(responseCode = "400", description = "Ошибка валидации patch", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "403", description = "Неверный internal token", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "404", description = "Карта не найдена", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun patchCard(
        @PathVariable cardId: String,
        @Parameter(description = "Внутренний токен", required = true)
        @RequestHeader("X-Internal-Token") token: String,
        @Valid @RequestBody request: PatchCardRequest
    ): CardResponse {
        if (token != catalogProperties.admin.internalToken) {
            throw ForbiddenException("Invalid internal token")
        }
        return catalogService.patchCard(cardId, request)
    }
}

