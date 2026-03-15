package org.gobziii.serservice.presentation.controller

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
import org.gobziii.serservice.presentation.dto.LoginRequest
import org.gobziii.serservice.presentation.dto.RefreshTokenRequest
import org.gobziii.serservice.presentation.dto.RegisterRequest
import org.gobziii.serservice.presentation.dto.TokenResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Auth", description = "Регистрация, вход по email и обновление токенов")
class AuthController(
    private val authService: AuthService
) {

    @PostMapping("/register")
    @Operation(
        summary = "Регистрация пользователя",
        description = "Создает нового пользователя по email и паролю, после чего выдает access/refresh токены."
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "201",
                description = "Пользователь зарегистрирован",
                content = [Content(schema = Schema(implementation = TokenResponse::class))]
            ),
            ApiResponse(
                responseCode = "400",
                description = "Ошибка валидации email/пароля",
                content = [Content(schema = Schema(implementation = ErrorResponse::class))]
            )
        ]
    )
    fun register(
        @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            description = "Email, пароль и опционально displayName",
            content = [Content(
                schema = Schema(implementation = RegisterRequest::class),
                examples = [ExampleObject(value = "{\"email\":\"makar@example.com\",\"password\":\"StrongPass123\",\"displayName\":\"Makar\"}")]
            )]
        )
        @Valid @RequestBody request: RegisterRequest,
        @Parameter(
            description = "Корреляционный ID запроса. Если не передан, сервер сгенерирует автоматически",
            example = "9cdf8930-02b1-4d36-a1c1-8cb68f1059dd"
        )
        @RequestHeader(name = "X-Request-Id", required = false) requestIdHeader: String?
    ): ResponseEntity<TokenResponse> {
        val requestId = requestIdHeader ?: UUID.randomUUID().toString()
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request, requestId))
    }

    @PostMapping("/login")
    @Operation(
        summary = "Вход пользователя",
        description = "Проверяет email и пароль, выдает новую пару access/refresh токенов."
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "200",
                description = "Вход выполнен",
                content = [Content(schema = Schema(implementation = TokenResponse::class))]
            ),
            ApiResponse(
                responseCode = "401",
                description = "Неверный email или пароль",
                content = [Content(schema = Schema(implementation = ErrorResponse::class))]
            )
        ]
    )
    fun login(
        @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            description = "Email и пароль",
            content = [Content(
                schema = Schema(implementation = LoginRequest::class),
                examples = [ExampleObject(value = "{\"email\":\"makar@example.com\",\"password\":\"StrongPass123\"}")]
            )]
        )
        @Valid @RequestBody request: LoginRequest,
        @Parameter(
            description = "Корреляционный ID запроса",
            example = "9cdf8930-02b1-4d36-a1c1-8cb68f1059dd"
        )
        @RequestHeader(name = "X-Request-Id", required = false) requestIdHeader: String?
    ): ResponseEntity<TokenResponse> {
        val requestId = requestIdHeader ?: UUID.randomUUID().toString()
        return ResponseEntity.ok(authService.login(request, requestId))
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

