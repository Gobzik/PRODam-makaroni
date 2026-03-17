package org.gobziii.eventsservice.presentation.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import org.gobziii.eventsservice.application.service.SeasonService
import org.gobziii.eventsservice.presentation.dto.AdminSeasonResponse
import org.gobziii.eventsservice.presentation.dto.AdminUpsertSeasonRequest
import org.gobziii.eventsservice.presentation.dto.ErrorResponse
import org.gobziii.eventsservice.presentation.dto.UpsertPlayerSeasonStatsRequest
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/admin/season")
@Validated
@Tag(name = "Admin Season", description = "Управление границами сезона")
class AdminSeasonController(
    private val seasonService: SeasonService
) {

    @PutMapping
    @Operation(summary = "Создать или обновить активный сезон")
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Сезон сохранён", content = [Content(schema = Schema(implementation = AdminSeasonResponse::class))]),
            ApiResponse(responseCode = "403", description = "Доступ запрещен", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "400", description = "Ошибка валидации дат", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun upsertSeason(
        request: HttpServletRequest,
        @Valid @RequestBody seasonRequest: AdminUpsertSeasonRequest
    ): ResponseEntity<AdminSeasonResponse> {
        // userId из JWT в AuthFilter
        val userId = request.getAttribute("userId") as? String
        require(userId != null) { "Authenticated user required" }
        return ResponseEntity.ok(seasonService.upsertAdminSeason(seasonRequest))
    }

    @PostMapping("/rollover")
    @Operation(summary = "Завершить текущий сезон и открыть новый с reset рейтинга")
    fun rolloverSeason(
        request: HttpServletRequest,
        @Valid @RequestBody seasonRequest: AdminUpsertSeasonRequest
    ): ResponseEntity<AdminSeasonResponse> {
        // userId из JWT в AuthFilter
        val userId = request.getAttribute("userId") as? String
        require(userId != null) { "Authenticated user required" }
        return ResponseEntity.ok(seasonService.rolloverSeason(seasonRequest))
    }

    @PostMapping("/stats")
    @Operation(summary = "Обновить статистику игрока в активном сезоне")
    fun upsertPlayerStats(
        request: HttpServletRequest,
        @Valid @RequestBody statsRequest: UpsertPlayerSeasonStatsRequest
    ): ResponseEntity<Void> {
        // userId из JWT в AuthFilter
        val userId = request.getAttribute("userId") as? String
        require(userId != null) { "Authenticated user required" }
        seasonService.upsertPlayerStats(statsRequest)
        return ResponseEntity.noContent().build()
    }
}

