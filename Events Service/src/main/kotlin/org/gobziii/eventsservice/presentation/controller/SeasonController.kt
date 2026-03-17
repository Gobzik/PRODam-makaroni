package org.gobziii.eventsservice.presentation.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import org.gobziii.eventsservice.application.service.SeasonService
import org.gobziii.eventsservice.presentation.dto.CurrentSeasonResponse
import org.gobziii.eventsservice.presentation.dto.ErrorResponse
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestAttribute
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/season")
@Validated
@Tag(name = "Season", description = "Текущий сезон и рейтинг")
class SeasonController(
    private val seasonService: SeasonService
) {

    @GetMapping("/current")
    @Operation(
        summary = "Текущий сезон",
        description = "Возвращает данные активного сезона, топ игроков и позицию текущего пользователя.",
        security = [SecurityRequirement(name = "bearerAuth")]
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Данные сезона получены", content = [Content(schema = Schema(implementation = CurrentSeasonResponse::class))]),
            ApiResponse(responseCode = "401", description = "Нужен Bearer JWT", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "404", description = "Активный сезон не найден", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun getCurrentSeason(
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String,
        @Parameter(description = "Количество игроков в топе", example = "50")
        @RequestParam(defaultValue = "50") topSize: Int
    ): ResponseEntity<CurrentSeasonResponse> = ResponseEntity.ok(seasonService.getCurrentSeason(userId, topSize))
}

