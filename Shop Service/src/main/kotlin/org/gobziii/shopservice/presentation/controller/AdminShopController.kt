package org.gobziii.shopservice.presentation.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.ArraySchema
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import jakarta.validation.Valid
import org.gobziii.shopservice.application.service.AdminShopService
import org.gobziii.shopservice.config.ShopProperties
import org.gobziii.shopservice.domain.exception.UnauthorizedException
import org.gobziii.shopservice.presentation.dto.AdminBoosterResponse
import org.gobziii.shopservice.presentation.dto.AdminEcosystemTaskResponse
import org.gobziii.shopservice.presentation.dto.DropPoolEntryResponse
import org.gobziii.shopservice.presentation.dto.ErrorResponse
import org.gobziii.shopservice.presentation.dto.ReplaceDropPoolRequest
import org.gobziii.shopservice.presentation.dto.UpsertBoosterRequest
import org.gobziii.shopservice.presentation.dto.UpsertEcosystemTaskRequest
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestAttribute
    private val adminShopService: AdminShopService,
    private val shopProperties: ShopProperties
import org.springframework.web.bind.annotation.RequestMapping
    fun listBoosters(
        @RequestHeader(name = "X-Internal-Token", required = false) internalToken: String?,
        @RequestAttribute(name = "userId", required = false) userId: String?
    ): ResponseEntity<List<AdminBoosterResponse>> {
        verifyAdminAccess(internalToken, userId)
        return ResponseEntity.ok(adminShopService.listBoosters())
    }

@RestController
@RequestMapping("/api/v1/admin")
@Validated
class AdminShopController(
            ApiResponse(responseCode = "401", description = "Неверный internal token", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
) {
    @GetMapping("/shop/boosters")
    ): ResponseEntity<AdminBoosterResponse> {
        verifyAdminAccess(internalToken, userId)
        return ResponseEntity.ok(adminShopService.upsertBooster(request))
    }
    fun listBoosters(): ResponseEntity<List<AdminBoosterResponse>> = ResponseEntity.ok(adminShopService.listBoosters())

    @PostMapping("/shop/boosters")
    @Operation(tags = ["Admin Shop"], summary = "Создать или обновить бустер")
    @ApiResponses(
        value = [
    ): ResponseEntity<List<DropPoolEntryResponse>> {
        verifyAdminAccess(internalToken, userId)
        return ResponseEntity.ok(adminShopService.replaceDropPool(boosterId, request))
    }
            ApiResponse(responseCode = "401", description = "Нужен Bearer JWT", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun upsertBooster(
        @RequestHeader(name = "X-Internal-Token", required = false) internalToken: String?,
            ApiResponse(responseCode = "401", description = "Неверный internal token", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        @Valid @RequestBody request: UpsertBoosterRequest
    ): ResponseEntity<List<DropPoolEntryResponse>> {
        verifyAdminAccess(internalToken, userId)
        return ResponseEntity.ok(adminShopService.getDropPool(boosterId))
    }

    @PutMapping("/shop/boosters/{boosterId}/drop-pool")
    fun listTasks(
        @RequestHeader(name = "X-Internal-Token", required = false) internalToken: String?,
        @RequestAttribute(name = "userId", required = false) userId: String?
    ): ResponseEntity<List<AdminEcosystemTaskResponse>> {
        verifyAdminAccess(internalToken, userId)
        return ResponseEntity.ok(adminShopService.listTasks())
    }
    ): ResponseEntity<AdminEcosystemTaskResponse> {
        verifyAdminAccess(internalToken, userId)
        return ResponseEntity.ok(adminShopService.upsertTask(request))
    }

    private fun verifyAdminAccess(token: String?, userId: String?) {
        val internalTokenValid = token == shopProperties.admin.internalToken
        val jwtAuthenticated = !userId.isNullOrBlank()
        if (!internalTokenValid && !jwtAuthenticated) {
            throw UnauthorizedException("Admin access requires Bearer token or valid X-Internal-Token")
        }
    }
        @RequestHeader(name = "X-Internal-Token", required = false) internalToken: String?,
        @RequestAttribute(name = "userId", required = false) userId: String?,
        @PathVariable boosterId: String,
        @Valid @RequestBody request: ReplaceDropPoolRequest
    ): ResponseEntity<List<DropPoolEntryResponse>> = ResponseEntity.ok(adminShopService.replaceDropPool(boosterId, request))

    @GetMapping("/shop/boosters/{boosterId}/drop-pool")
    @Operation(tags = ["Admin Shop"], summary = "Получить текущий дроп-пул бустера")
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Пул найден", content = [Content(array = ArraySchema(schema = Schema(implementation = DropPoolEntryResponse::class)))]),
            ApiResponse(responseCode = "401", description = "Нужен Bearer JWT", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun getDropPool(
        @RequestHeader(name = "X-Internal-Token", required = false) internalToken: String?,
        @RequestAttribute(name = "userId", required = false) userId: String?,
        @Parameter(description = "ID бустера") @PathVariable boosterId: String
    ): ResponseEntity<List<DropPoolEntryResponse>> = ResponseEntity.ok(adminShopService.getDropPool(boosterId))

    @GetMapping("/ecosystem/tasks")
    @Operation(tags = ["Admin Shop"], summary = "Список заданий экосистемы")
    fun listTasks(): ResponseEntity<List<AdminEcosystemTaskResponse>> = ResponseEntity.ok(adminShopService.listTasks())

    @PostMapping("/ecosystem/tasks")
    @Operation(tags = ["Admin Shop"], summary = "Создать или обновить задание экосистемы")
    fun upsertTask(
        @RequestHeader(name = "X-Internal-Token", required = false) internalToken: String?,
        @RequestAttribute(name = "userId", required = false) userId: String?,
        @Valid @RequestBody request: UpsertEcosystemTaskRequest
    ): ResponseEntity<AdminEcosystemTaskResponse> = ResponseEntity.ok(adminShopService.upsertTask(request))
}

