package org.gobziii.serservice.presentation.controller

import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import org.gobziii.serservice.application.service.AuthService
import org.gobziii.serservice.presentation.dto.ErrorResponse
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
@Tag(name = "Auth", description = "Аутентификация по OTP и обновление токенов")
class AuthController(
    private val authService: AuthService
) {

    @PostMapping("/otp/request")
    @Operation(
        summary = "Запросить OTP-код",
        description = "Создает OTP-сессию для номера телефона. Мобильный клиент сохраняет otpSessionId и затем вызывает /api/v1/auth/otp/verify."
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "200",
                description = "OTP-сессия создана",
                content = [Content(schema = Schema(implementation = RequestOtpResponse::class))]
            ),
            ApiResponse(
                responseCode = "400",
                description = "Невалидный номер телефона или тело запроса",
                content = [Content(schema = Schema(implementation = ErrorResponse::class))]
            ),
            ApiResponse(
                responseCode = "429",
                description = "Превышен лимит запросов OTP",
                content = [Content(schema = Schema(implementation = ErrorResponse::class))]
            )
        ]
    )
    fun requestOtp(
        @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            description = "Телефон и optional deviceId",
            content = [Content(
                schema = Schema(implementation = RequestOtpRequest::class),
                examples = [ExampleObject(value = "{\"phone\":\"+79991234567\",\"deviceId\":\"ios-iphone15pro-7f3d4c\"}")]
            )]
        )
        @Valid @RequestBody request: RequestOtpRequest,
        @Parameter(hidden = true)
        httpRequest: HttpServletRequest,
        @Parameter(
            description = "Корреляционный ID запроса. Если не передан, сервер сгенерирует автоматически",
            example = "9cdf8930-02b1-4d36-a1c1-8cb68f1059dd"
        )
        @RequestHeader(name = "X-Request-Id", required = false) requestIdHeader: String?
    ): ResponseEntity<RequestOtpResponse> {
        val requestId = requestIdHeader ?: UUID.randomUUID().toString()
        val ip = httpRequest.getHeader("X-Forwarded-For")?.split(",")?.firstOrNull()?.trim() ?: httpRequest.remoteAddr
        return ResponseEntity.ok(authService.requestOtp(request.phone, request.deviceId, ip, requestId))
    }

    @PostMapping("/otp/verify")
    @Operation(
        summary = "Подтвердить OTP и получить токены",
        description = "Проверяет OTP-код и выдает accessToken/refreshToken для дальнейшей авторизации мобильного клиента."
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "200",
                description = "OTP подтвержден, токены выданы",
                content = [Content(schema = Schema(implementation = TokenResponse::class))]
            ),
            ApiResponse(
                responseCode = "400",
                description = "Невалидный/просроченный OTP или неверные входные данные",
                content = [Content(schema = Schema(implementation = ErrorResponse::class))]
            ),
            ApiResponse(
                responseCode = "429",
                description = "Превышены попытки проверки OTP",
                content = [Content(schema = Schema(implementation = ErrorResponse::class))]
            )
        ]
    )
    fun verifyOtp(
        @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            description = "otpSessionId, телефон и шестизначный OTP",
            content = [Content(
                schema = Schema(implementation = VerifyOtpRequest::class),
                examples = [ExampleObject(value = "{\"otpSessionId\":\"otp_9f9ca3f6d7\",\"phone\":\"+79991234567\",\"otpCode\":\"123456\"}")]
            )]
        )
        @Valid @RequestBody request: VerifyOtpRequest,
        @Parameter(
            description = "Корреляционный ID запроса",
            example = "9cdf8930-02b1-4d36-a1c1-8cb68f1059dd"
        )
        @RequestHeader(name = "X-Request-Id", required = false) requestIdHeader: String?
    ): ResponseEntity<TokenResponse> {
        val requestId = requestIdHeader ?: UUID.randomUUID().toString()
        return ResponseEntity.ok(authService.verifyOtp(request.otpSessionId, request.phone, request.otpCode, requestId))
    }

    @PostMapping("/token/refresh")
    @Operation(
        summary = "Обновить access token",
        description = "Принимает refresh token и возвращает новую пару токенов. Используйте перед истечением access token или при 401."
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "200",
                description = "Токены успешно обновлены",
                content = [Content(schema = Schema(implementation = TokenResponse::class))]
            ),
            ApiResponse(
                responseCode = "401",
                description = "Refresh token невалиден, отозван или истек",
                content = [Content(schema = Schema(implementation = ErrorResponse::class))]
            ),
            ApiResponse(
                responseCode = "400",
                description = "Невалидное тело запроса",
                content = [Content(schema = Schema(implementation = ErrorResponse::class))]
            )
        ]
    )
    fun refresh(
        @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            description = "Refresh token для продления сессии",
            content = [Content(
                schema = Schema(implementation = RefreshTokenRequest::class),
                examples = [ExampleObject(value = "{\"refreshToken\":\"eyJhbGciOiJIUzI1NiJ9.refresh.payload\"}")]
            )]
        )
        @Valid @RequestBody request: RefreshTokenRequest,
        @Parameter(
            description = "Корреляционный ID запроса",
            example = "9cdf8930-02b1-4d36-a1c1-8cb68f1059dd"
        )
        @RequestHeader(name = "X-Request-Id", required = false) requestIdHeader: String?
    ): ResponseEntity<TokenResponse> {
        val requestId = requestIdHeader ?: UUID.randomUUID().toString()
        return ResponseEntity.ok(authService.refresh(request.refreshToken, requestId))
    }
}

