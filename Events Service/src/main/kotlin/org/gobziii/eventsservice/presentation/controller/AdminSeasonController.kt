package org.gobziii.eventsservice.presentation.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.gobziii.eventsservice.application.service.SeasonService
import org.gobziii.eventsservice.config.AuthProperties
import org.gobziii.eventsservice.presentation.dto.AdminSeasonResponse
import org.gobziii.eventsservice.presentation.dto.AdminUpsertSeasonRequest
import org.gobziii.eventsservice.presentation.dto.ErrorResponse
import org.gobziii.eventsservice.presentation.dto.UpsertPlayerSeasonStatsRequest
import org.gobziii.eventsservice.presentation.exception.ForbiddenException
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/admin/season")
@Validated
@Tag(name = "Admin Season", description = "Управление границами сезона")
class AdminSeasonController(
    private val seasonService: SeasonService,
    private val authProperties: AuthProperties
) {

    @PutMapping
    @Operation(summary = "Создать или обновить активный сезон")
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Сезон сохранён", content = [Content(schema = Schema(implementation = AdminSeasonResponse::class))]),
            ApiResponse(responseCode = "403", description = "Неверный X-Admin-Token", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "400", description = "Ошибка валидации дат", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun upsertSeason(
        @Parameter(description = "Токен администратора", required = true)
        @RequestHeader("X-Admin-Token") adminToken: String,
        @Valid @RequestBody request: AdminUpsertSeasonRequest
    ): ResponseEntity<AdminSeasonResponse> {
        requireAdminToken(adminToken)
        return ResponseEntity.ok(seasonService.upsertAdminSeason(request))
    }

    @PostMapping("/rollover")
    @Operation(summary = "Завершить текущий сезон и открыть новый с reset рейтинга")
    fun rolloverSeason(
        @RequestHeader("X-Admin-Token") adminToken: String,
        @Valid @RequestBody request: AdminUpsertSeasonRequest
    ): ResponseEntity<AdminSeasonResponse> {
        requireAdminToken(adminToken)
        return ResponseEntity.ok(seasonService.rolloverSeason(request))
    }

    @PostMapping("/stats")
    @Operation(summary = "Обновить статистику игрока в активном сезоне")
    fun upsertPlayerStats(
        @RequestHeader("X-Admin-Token") adminToken: String,
        @Valid @RequestBody request: UpsertPlayerSeasonStatsRequest
    ): ResponseEntity<Void> {
        requireAdminToken(adminToken)
        seasonService.upsertPlayerStats(request)
        return ResponseEntity.noContent().build()
    }

    private fun requireAdminToken(adminToken: String) {
        if (adminToken != authProperties.adminToken) {
            throw ForbiddenException("Invalid admin token")
        }
    }
}

