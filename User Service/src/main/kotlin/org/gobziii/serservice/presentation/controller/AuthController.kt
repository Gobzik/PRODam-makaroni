package org.gobziii.serservice.presentation.controller

import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import org.gobziii.serservice.application.service.AuthService
import org.gobziii.serservice.presentation.dto.RefreshTokenRequest
import org.gobziii.serservice.presentation.dto.RequestOtpRequest
import org.gobziii.serservice.presentation.dto.RequestOtpResponse
import org.gobziii.serservice.presentation.dto.TokenResponse
import org.gobziii.serservice.presentation.dto.VerifyOtpRequest
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/auth")
class AuthController(
    private val authService: AuthService
) {

    @PostMapping("/otp/request")
    fun requestOtp(
        @Valid @RequestBody request: RequestOtpRequest,
        httpRequest: HttpServletRequest,
        @RequestHeader(name = "X-Request-Id", required = false) requestIdHeader: String?
    ): ResponseEntity<RequestOtpResponse> {
        val requestId = requestIdHeader ?: UUID.randomUUID().toString()
        val ip = httpRequest.getHeader("X-Forwarded-For")?.split(",")?.firstOrNull()?.trim() ?: httpRequest.remoteAddr
        return ResponseEntity.ok(authService.requestOtp(request.phone, request.deviceId, ip, requestId))
    }

    @PostMapping("/otp/verify")
    fun verifyOtp(
        @Valid @RequestBody request: VerifyOtpRequest,
        @RequestHeader(name = "X-Request-Id", required = false) requestIdHeader: String?
    ): ResponseEntity<TokenResponse> {
        val requestId = requestIdHeader ?: UUID.randomUUID().toString()
        return ResponseEntity.ok(authService.verifyOtp(request.otpSessionId, request.phone, request.otpCode, requestId))
    }

    @PostMapping("/token/refresh")
    fun refresh(
        @Valid @RequestBody request: RefreshTokenRequest,
        @RequestHeader(name = "X-Request-Id", required = false) requestIdHeader: String?
    ): ResponseEntity<TokenResponse> {
        val requestId = requestIdHeader ?: UUID.randomUUID().toString()
        return ResponseEntity.ok(authService.refresh(request.refreshToken, requestId))
    }
}

