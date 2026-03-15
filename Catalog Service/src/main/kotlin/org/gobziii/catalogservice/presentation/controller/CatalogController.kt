package org.gobziii.catalogservice.presentation.controller

import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.gobziii.catalogservice.application.service.CatalogService
import org.gobziii.catalogservice.config.CatalogProperties
import org.gobziii.catalogservice.domain.model.CardRarity
import org.gobziii.catalogservice.domain.model.CardStatus
import org.gobziii.catalogservice.presentation.dto.CardResponse
import org.gobziii.catalogservice.presentation.dto.PatchCardRequest
import org.gobziii.catalogservice.presentation.exception.ForbiddenException
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1")
@Validated
class CatalogController(
    private val catalogService: CatalogService,
    private val catalogProperties: CatalogProperties
) {
    @GetMapping("/cards")
    fun getCards(
        @RequestParam(required = false) rarity: CardRarity?,
        @RequestParam(required = false) status: CardStatus?,
        @RequestParam(required = false) query: String?,
        @RequestParam(defaultValue = "50") @Min(1) @Max(100) limit: Int,
        @RequestParam(defaultValue = "0") @Min(0) offset: Int
    ): List<CardResponse> {
        return catalogService.listCards(rarity, status, query, limit, offset)
    }

    @GetMapping("/cards/{cardId}")
    fun getCardById(@PathVariable cardId: String): CardResponse {
        return catalogService.getCardById(cardId)
    }

    @PatchMapping("/admin/cards/{cardId}")
    fun patchCard(
        @PathVariable cardId: String,
        @RequestHeader("X-Internal-Token") token: String,
        @Valid @RequestBody request: PatchCardRequest
    ): CardResponse {
        if (token != catalogProperties.admin.internalToken) {
            throw ForbiddenException("Invalid internal token")
        }
        return catalogService.patchCard(cardId, request)
    }
}

