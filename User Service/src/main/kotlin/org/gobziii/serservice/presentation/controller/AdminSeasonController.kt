package org.gobziii.serservice.presentation.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.gobziii.serservice.application.service.SeasonService
import org.gobziii.serservice.config.AuthProperties
import org.gobziii.serservice.domain.exception.ForbiddenException
import org.gobziii.serservice.presentation.dto.AdminSeasonResponse
import org.gobziii.serservice.presentation.dto.AdminUpsertSeasonRequest
import org.gobziii.serservice.presentation.dto.ErrorResponse
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/admin")
@Validated
@Tag(name = "Admin Season", description = "Управление сезоном (только для администраторов)")
class AdminSeasonController(
    private val seasonService: SeasonService,
    private val authProperties: AuthProperties
) {

    /**
     * Создаёт или обновляет активный сезон.
     *
     * Требует заголовок `X-Admin-Token`.
     *
     * - Если активного сезона нет → создаёт новый и активирует.
     * - Если активный сезон есть → обновляет его поля (name, startsAt, endsAt).
     *   Если переданный `endsAt` уже в прошлом → закрывает сезон (isActive=false).
     */
    @PutMapping("/season")
    @Operation(
        summary = "Создать или обновить активный сезон",
        description = """
            Создаёт новый активный сезон, если ни одного нет.
            Обновляет поля существующего, если он уже есть.
            Если переданный `endsAt` в прошлом — закрывает текущий сезон.
            Требует заголовок X-Admin-Token.
        """
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Сезон сохранён", content = [Content(schema = Schema(implementation = AdminSeasonResponse::class))]),
            ApiResponse(responseCode = "400", description = "Ошибка валидации (endsAt <= startsAt)", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "403", description = "Неверный X-Admin-Token", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun upsertSeason(
        @Parameter(description = "Токен администратора", required = true)
        @RequestHeader("X-Admin-Token") adminToken: String,
        @Valid @RequestBody request: AdminUpsertSeasonRequest
    ): ResponseEntity<AdminSeasonResponse> {
        if (adminToken != authProperties.adminToken) {
            throw ForbiddenException("Invalid admin token")
        }
        return ResponseEntity.ok(seasonService.upsertAdminSeason(request))
    }
}

