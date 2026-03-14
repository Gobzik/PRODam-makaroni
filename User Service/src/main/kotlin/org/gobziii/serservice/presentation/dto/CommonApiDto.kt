package org.gobziii.serservice.presentation.dto

import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

@Schema(description = "Стандартный формат ошибки API")
data class ErrorResponse(
    @field:Schema(description = "HTTP статус", example = "401")
    val status: Int,
    @field:Schema(description = "Краткое название ошибки", example = "Unauthorized")
    val error: String,
    @field:Schema(description = "Человекочитаемое сообщение", example = "Missing Authorization header")
    val message: String,
    @field:Schema(description = "Время формирования ошибки (UTC, ISO-8601)", example = "2026-03-14T19:40:15Z")
    val timestamp: Instant? = null
)

@Schema(description = "Техническое состояние сервиса")
data class HealthResponse(
    @field:Schema(description = "Итоговый статус системы", example = "UP")
    val status: String,
    @field:Schema(description = "Доступность базы данных")
    val database: Boolean,
    @field:Schema(description = "Доступность Redis")
    val redis: Boolean,
    @field:Schema(description = "Время проверки (UTC, ISO-8601)", example = "2026-03-14T19:40:15Z")
    val timestamp: Instant
)

