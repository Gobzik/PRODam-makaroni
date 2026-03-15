package org.gobziii.serservice.presentation.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

@Schema(description = "Запрос на отправку OTP-кода для входа/регистрации")
data class RequestOtpRequest(
    @field:NotBlank
    @field:Pattern(regexp = "^\\+?[1-9]\\d{9,14}$", message = "phone must be E.164-like")
    @field:Schema(
        description = "Номер телефона пользователя в формате E.164",
        example = "+79991234567"
    )
    val phone: String,
    @field:Schema(
        description = "Идентификатор устройства (рекомендуется для антифрода и аналитики)",
        example = "ios-iphone15pro-7f3d4c"
    )
    val deviceId: String? = null
)

@Schema(description = "Ответ на запрос OTP")
data class RequestOtpResponse(
    @field:Schema(description = "Идентификатор OTP-сессии, нужен для шага verify", example = "otp_9f9ca3f6d7")
    val otpSessionId: String,
    @field:Schema(description = "Время истечения OTP-сессии (UTC, ISO-8601)", example = "2026-03-14T19:40:15Z")
    val expiresAt: Instant,
    @field:Schema(
        description = "Только для dev/test окружений: сгенерированный OTP-код. В production обычно null",
        example = "123456",
        nullable = true
    )
    val debugOtpCode: String? = null
)

@Schema(description = "Запрос на подтверждение OTP-кода")
data class VerifyOtpRequest(
    @field:NotBlank
    @field:Schema(description = "Идентификатор OTP-сессии из /auth/otp/request", example = "otp_9f9ca3f6d7")
    val otpSessionId: String,
    @field:NotBlank
    @field:Pattern(regexp = "^\\+?[1-9]\\d{9,14}$", message = "phone must be E.164-like")
    @field:Schema(description = "Телефон в формате E.164", example = "+79991234567")
    val phone: String,
    @field:NotBlank
    @field:Size(min = 6, max = 6)
    @field:Schema(description = "Шестизначный OTP-код", example = "123456")
    val otpCode: String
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

