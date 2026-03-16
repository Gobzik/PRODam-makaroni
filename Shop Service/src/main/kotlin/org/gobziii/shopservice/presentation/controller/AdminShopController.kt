package org.gobziii.shopservice.presentation.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.ArraySchema
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.parameters.RequestBody as SwaggerRequestBody
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import jakarta.validation.Valid
import org.gobziii.shopservice.application.service.AdminShopService
import org.gobziii.shopservice.presentation.dto.AdminBoosterResponse
import org.gobziii.shopservice.presentation.dto.AdminEcosystemTaskResponse
import org.gobziii.shopservice.presentation.dto.CreateBoosterRequestDoc
import org.gobziii.shopservice.presentation.dto.CreateEcosystemTaskRequestDoc
import org.gobziii.shopservice.presentation.dto.DropPoolEntryResponse
import org.gobziii.shopservice.presentation.dto.ErrorResponse
import org.gobziii.shopservice.presentation.dto.ReplaceDropPoolRequest
import org.gobziii.shopservice.presentation.dto.UpsertBoosterRequest
import org.gobziii.shopservice.presentation.dto.UpsertEcosystemTaskRequest
import org.gobziii.shopservice.presentation.dto.UpdateBoosterRequestDoc
import org.gobziii.shopservice.presentation.dto.UpdateEcosystemTaskRequestDoc
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestAttribute
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/admin")
@Validated
class AdminShopController(
    private val adminShopService: AdminShopService
) {
    @GetMapping("/shop/boosters")
    @Operation(tags = ["Admin Shop"], summary = "Список бустеров")
    fun listBoosters(
        @Parameter(hidden = true) @RequestAttribute("userId") _userId: String
    ): ResponseEntity<List<AdminBoosterResponse>> = ResponseEntity.ok(adminShopService.listBoosters())

    @PostMapping("/shop/boosters")
    @Operation(
        tags = ["Admin Shop"],
        summary = "Создать или обновить бустер",
        description = "Если `id` не передан — создается новый бустер с автоматически сгенерированным UUID. Если `id` передан — обновляется существующий бустер с этим ID.",
        security = [SecurityRequirement(name = "bearerAuth")]
    )
    @SwaggerRequestBody(
        required = true,
        description = "Один и тот же endpoint поддерживает два режима: create без `id` и update с `id`.",
        content = [Content(schema = Schema(oneOf = [CreateBoosterRequestDoc::class, UpdateBoosterRequestDoc::class]))]
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Бустер сохранен", content = [Content(schema = Schema(implementation = AdminBoosterResponse::class))]),
            ApiResponse(responseCode = "401", description = "Нужен Bearer JWT", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "404", description = "При update передан несуществующий id", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun upsertBooster(
        @Parameter(hidden = true) @RequestAttribute("userId") _userId: String,
        @Valid @RequestBody request: UpsertBoosterRequest
    ): ResponseEntity<AdminBoosterResponse> = ResponseEntity.ok(adminShopService.upsertBooster(request))

    @DeleteMapping("/shop/boosters/{boosterId}")
    @Operation(tags = ["Admin Shop"], summary = "Удалить бустер")
    fun deleteBooster(
        @Parameter(hidden = true) @RequestAttribute("userId") _userId: String,
        @Parameter(description = "ID бустера") @PathVariable boosterId: String
    ): ResponseEntity<Void> {
        adminShopService.deleteBooster(boosterId)
        return ResponseEntity.noContent().build()
    }

    @PutMapping("/shop/boosters/{boosterId}/drop-pool")
    @Operation(tags = ["Admin Shop"], summary = "Полная замена дроп-пула бустера")
    fun replaceDropPool(
        @Parameter(hidden = true) @RequestAttribute("userId") _userId: String,
        @Parameter(description = "ID бустера") @PathVariable boosterId: String,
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
        @Parameter(hidden = true) @RequestAttribute("userId") _userId: String,
        @Parameter(description = "ID бустера") @PathVariable boosterId: String
    ): ResponseEntity<List<DropPoolEntryResponse>> = ResponseEntity.ok(adminShopService.getDropPool(boosterId))

    @GetMapping("/ecosystem/tasks")
    @Operation(tags = ["Admin Shop"], summary = "Список заданий экосистемы")
    fun listTasks(
        @Parameter(hidden = true) @RequestAttribute("userId") _userId: String
    ): ResponseEntity<List<AdminEcosystemTaskResponse>> = ResponseEntity.ok(adminShopService.listTasks())

    @PostMapping("/ecosystem/tasks")
    @Operation(
        tags = ["Admin Shop"],
        summary = "Создать или обновить задание экосистемы",
        description = "Если `id` не передан — создается новое задание с автоматически сгенерированным UUID. Если `id` передан — обновляется существующее задание с этим ID.",
        security = [SecurityRequirement(name = "bearerAuth")]
    )
    @SwaggerRequestBody(
        required = true,
        description = "Один и тот же endpoint поддерживает два режима: create без `id` и update с `id`.",
        content = [Content(schema = Schema(oneOf = [CreateEcosystemTaskRequestDoc::class, UpdateEcosystemTaskRequestDoc::class]))]
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Задание сохранено", content = [Content(schema = Schema(implementation = AdminEcosystemTaskResponse::class))]),
            ApiResponse(responseCode = "401", description = "Нужен Bearer JWT", content = [Content(schema = Schema(implementation = ErrorResponse::class))]),
            ApiResponse(responseCode = "404", description = "При update передан несуществующий id", content = [Content(schema = Schema(implementation = ErrorResponse::class))])
        ]
    )
    fun upsertTask(
        @Parameter(hidden = true) @RequestAttribute("userId") _userId: String,
        @Valid @RequestBody request: UpsertEcosystemTaskRequest
    ): ResponseEntity<AdminEcosystemTaskResponse> = ResponseEntity.ok(adminShopService.upsertTask(request))
}

