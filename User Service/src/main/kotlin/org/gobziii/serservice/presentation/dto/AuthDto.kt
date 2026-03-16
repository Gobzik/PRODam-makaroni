package org.gobziii.serservice.presentation.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.Size
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

@Schema(description = "Запрос на регистрацию пользователя по email и паролю")
data class RegisterRequest(
    @field:NotBlank
    @field:Email(message = "email must be valid")
    @field:Size(max = 255)
    @field:Schema(
        description = "Email пользователя",
        example = "makar@example.com"
    )
    val email: String,
    @field:NotBlank
    @field:Size(min = 8, max = 72)
    @field:Schema(
        description = "Пароль (8..72 символов)",
        example = "StrongPass123"
    )
    val password: String,
    @field:Size(min = 2, max = 32)
    @field:Schema(description = "Отображаемое имя (опционально)", nullable = true, example = "Makar")
    val displayName: String? = null
)

@Schema(description = "Запрос на вход по email и паролю")
data class LoginRequest(
    @field:NotBlank
    @field:Email(message = "email must be valid")
    @field:Size(max = 255)
    @field:Schema(description = "Email пользователя", example = "makar@example.com")
    val email: String,
    @field:NotBlank
    @field:Size(min = 8, max = 72)
    @field:Schema(description = "Пароль пользователя", example = "StrongPass123")
    val password: String
)

@Schema(description = "Запрос на обновление access/refresh токенов")
data class RefreshTokenRequest(
    @field:NotBlank
    @field:Schema(description = "Действующий refresh token", example = "eyJhbGciOiJIUzI1NiJ9.refresh.payload")
    val refreshToken: String
)

@Schema(description = "Пара access/refresh токенов после успешной авторизации")
data class TokenResponse(
    @field:Schema(description = "JWT access token для Authorization: Bearer <token>")
    val accessToken: String,
    @field:Schema(description = "Refresh token для обновления сессии")
    val refreshToken: String,
    @field:Schema(description = "Срок действия access token (UTC, ISO-8601)", example = "2026-03-14T20:10:15Z")
    val accessTokenExpiresAt: Instant,
    @field:Schema(description = "Срок действия refresh token (UTC, ISO-8601)", example = "2026-03-21T19:55:15Z")
    val refreshTokenExpiresAt: Instant,
    @field:Schema(description = "ID пользователя", example = "7dc8f5da-0e4f-4c80-8773-53de4ad2f8d2")
    val userId: String
)

