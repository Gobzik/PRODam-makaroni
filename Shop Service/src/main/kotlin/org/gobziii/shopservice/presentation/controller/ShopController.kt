package org.gobziii.shopservice.presentation.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.ArraySchema
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import jakarta.validation.constraints.NotBlank
import org.gobziii.shopservice.application.service.ShopService
import org.gobziii.shopservice.presentation.dto.EcosystemTaskResponse
import org.gobziii.shopservice.presentation.dto.ErrorResponse
import org.gobziii.shopservice.presentation.dto.PurchaseBoosterResponse
import org.gobziii.shopservice.presentation.dto.SimulateTaskResponse
import org.gobziii.shopservice.presentation.dto.StorefrontBoosterResponse
import org.gobziii.shopservice.presentation.dto.TaskClaimResponse
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestAttribute
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1")
@Validated
class ShopController(
    private val shopService: ShopService
) {
    @GetMapping("/shop/storefront")
    @Operation(
        tags = ["Shop"],
        summary = "Получить витрину магазина",
        description = "Возвращает все доступные для продажи бустеры с кратким превью содержимого."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Витрина магазина", content = [Content(array = ArraySchema(schema = Schema(implementation = StorefrontBoosterResponse::class)))]),
            ApiResponse(responseCode = "503", description = "Каталог временно недоступен", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun getStorefront(): ResponseEntity<List<StorefrontBoosterResponse>> = ResponseEntity.ok(shopService.getStorefront())

    @PostMapping("/shop/boosters/{boosterId}/purchase")
    @Operation(
        tags = ["Shop"],
        summary = "Купить бустер",
        description = "Покупает бустер за монеты, выполняет детерминированный ролл карт по request id и начисляет карты в коллекцию.",
        security = [SecurityRequirement(name = "bearerAuth")]
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Бустер куплен", content = [Content(schema = Schema(implementation = PurchaseBoosterResponse::class))]),
            ApiResponse(responseCode = "400", description = "Ошибка валидации или недостаточно монет", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "401", description = "Проблема с access token", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "409", description = "requestId уже занят другой покупкой", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "503", description = "Зависимый сервис недоступен", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun purchaseBooster(
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String,
        @RequestHeader(name = "Authorization") authorizationHeader: String,
        @PathVariable @NotBlank boosterId: String,
        @RequestHeader(name = "X-Request-Id", required = false) requestIdHeader: String?
    ): ResponseEntity<PurchaseBoosterResponse> {
        val requestId = requestIdHeader ?: UUID.randomUUID().toString()
        return ResponseEntity.ok(shopService.purchaseBooster(userId, authorizationHeader, requestId, boosterId))
    }

    @GetMapping("/ecosystem/tasks")
    @Operation(
        tags = ["Ecosystem"],
        summary = "Получить список заданий экосистемы",
        description = "Возвращает доступные задания, текущий прогресс, статус completion и возможность claim.",
        security = [SecurityRequirement(name = "bearerAuth")]
    )
    fun getTasks(
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String
    ): ResponseEntity<List<EcosystemTaskResponse>> = ResponseEntity.ok(shopService.getTasks(userId))

    @PostMapping("/ecosystem/tasks/{taskId}/simulate")
    @Operation(
        tags = ["Ecosystem"],
        summary = "Симулировать выполнение задания",
        description = "Добавляет прогресс по заданию без потери ранее накопленного состояния.",
        security = [SecurityRequirement(name = "bearerAuth")]
    )
    fun simulateTask(
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String,
        @PathVariable @NotBlank taskId: String
    ): ResponseEntity<SimulateTaskResponse> = ResponseEntity.ok(shopService.simulateTask(userId, taskId))

    @PostMapping("/ecosystem/tasks/{taskId}/claim")
    @Operation(
        tags = ["Ecosystem"],
        summary = "Получить награду за задание",
        description = "Idempotent claim: повторный вызов не списывает/не начисляет награду второй раз.",
        security = [SecurityRequirement(name = "bearerAuth")]
    )
    fun claimTask(
        @Parameter(hidden = true) @RequestAttribute("userId") userId: String,
        @RequestHeader(name = "Authorization") authorizationHeader: String,
        @PathVariable @NotBlank taskId: String,
        @RequestHeader(name = "X-Request-Id", required = false) requestIdHeader: String?
    ): ResponseEntity<TaskClaimResponse> {
        val requestId = requestIdHeader ?: UUID.randomUUID().toString()
        return ResponseEntity.ok(shopService.claimTask(userId, authorizationHeader, taskId, requestId))
    }
}

