package org.gobziii.serservice.presentation.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.time.Instant

data class RequestOtpRequest(
    @field:NotBlank
    @field:Pattern(regexp = "^\\+?[1-9]\\d{9,14}$", message = "phone must be E.164-like")
    val phone: String,
    val deviceId: String? = null
)

data class RequestOtpResponse(
    val otpSessionId: String,
    val expiresAt: Instant,
    val debugOtpCode: String? = null
)

data class VerifyOtpRequest(
    @field:NotBlank
    val otpSessionId: String,
    @field:NotBlank
    @field:Pattern(regexp = "^\\+?[1-9]\\d{9,14}$", message = "phone must be E.164-like")
    val phone: String,
    @field:NotBlank
    @field:Size(min = 6, max = 6)
    val otpCode: String
)

data class RefreshTokenRequest(
    @field:NotBlank
    val refreshToken: String
)

data class TokenResponse(
    val accessToken: String,
    val refreshToken: String,
    val accessTokenExpiresAt: Instant,
    val refreshTokenExpiresAt: Instant,
    val userId: String
)

