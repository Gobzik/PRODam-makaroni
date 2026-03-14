package org.gobziii.serservice.presentation.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import org.gobziii.serservice.application.service.AuditService
import org.gobziii.serservice.config.AuthProperties
import org.gobziii.serservice.domain.exception.ForbiddenException
import org.gobziii.serservice.presentation.dto.AuditEventResponse
import org.gobziii.serservice.presentation.dto.ErrorResponse
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/internal/audit")
@Tag(name = "Internal", description = "Внутренние endpoint-ы для сервисов и админ-инструментов")
class AuditController(
    private val auditService: AuditService,
    private val authProperties: AuthProperties
) {
    @GetMapping
    @Operation(
        summary = "Получить последние события аудита",
        description = "Внутренний endpoint. Требует service-to-service заголовок X-Internal-Token. Для мобильного клиента обычно не используется напрямую."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "События аудита получены", content = [Content(schema = Schema(implementation = AuditEventResponse::class))]),
            ApiResponse(responseCode = "403", description = "Неверный X-Internal-Token", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun latest(
        @Parameter(
            description = "Внутренний токен для межсервисного доступа",
            example = "local-internal-token",
            required = true
        )
        @RequestHeader("X-Internal-Token") token: String
    ): ResponseEntity<List<AuditEventResponse>> {
        if (token != authProperties.internalAuditToken) {
            throw ForbiddenException("Invalid internal token")
        }
        return ResponseEntity.ok(auditService.latest())
    }
}

