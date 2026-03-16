package org.gobziii.shopservice.presentation.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.Valid
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.gobziii.shopservice.domain.model.BoosterPoolType
import java.time.Instant

@Schema(description = "Стандартная ошибка API")
data class ErrorResponse(
    @field:Schema(description = "HTTP status", example = "400")
    val status: Int,
    @field:Schema(description = "Причина", example = "Bad Request")
    val error: String,
    @field:Schema(description = "Сообщение", example = "Insufficient coins")
    val message: String,
    @field:Schema(description = "Время", example = "2026-03-16T14:00:00Z")
    val timestamp: Instant = Instant.now()
)

@Schema(description = "Состояние Shop Service")
data class HealthResponse(
    val status: String,
    val database: Boolean,
    val timestamp: Instant
)

@Schema(description = "Превью карты в магазине")
data class ShopCardPreviewResponse(
    val id: String,
    val name: String,
    val rarity: String,
    val topPower: Int,
    val rightPower: Int,
    val bottomPower: Int,
    val leftPower: Int,
    val artworkUrl: String?
)

@Schema(description = "Краткое описание пула выпадения")
data class DropPoolSummaryResponse(
    val standardEntries: Int,
    val guaranteedEntries: Int
)

@Schema(description = "Товар магазина: бустер")
data class StorefrontBoosterResponse(
    val id: String,
    val name: String,
    val description: String?,
    val priceCoins: Int,
    val cardsPerPack: Int,
    val guaranteedCards: Int,
    val previewCards: List<ShopCardPreviewResponse>,
    val dropPoolSummary: DropPoolSummaryResponse
)

@Schema(description = "Ответ на покупку бустера")
data class PurchaseBoosterResponse(
    val purchaseId: String,
    val requestId: String,
    val boosterId: String,
    val boosterName: String,
    val priceCoins: Int,
    val remainingCoins: Int,
    val grantedCards: List<ShopCardPreviewResponse>,
    val purchasedAt: Instant
)

@Schema(description = "Задание экосистемы")
data class EcosystemTaskResponse(
    val id: String,
    val title: String,
    val description: String,
    val actionLabel: String,
    val rewardCoins: Int,
    val targetProgress: Int,
    val currentProgress: Int,
    val isCompleted: Boolean,
    val isClaimed: Boolean,
    val canClaim: Boolean
)

@Schema(description = "Ответ после симуляции прогресса задания")
data class SimulateTaskResponse(
    val task: EcosystemTaskResponse
)

@Schema(description = "Ответ на получение награды за задание")
data class TaskClaimResponse(
    val taskId: String,
    val rewardCoins: Int,
    val coinsBalance: Int,
    val claimedAt: Instant
)

@Schema(description = "Создание или обновление бустера")
data class UpsertBoosterRequest(
    @field:NotBlank
    @field:Size(max = 64)
    val id: String,
    @field:NotBlank
    @field:Size(max = 128)
    val name: String,
    @field:Size(max = 512)
    val description: String? = null,
    @field:Min(0)
    val priceCoins: Int,
    @field:Min(1)
    val cardsPerPack: Int,
    @field:Min(0)
    val guaranteedCards: Int = 0,
    val enabled: Boolean = true,
    @field:Min(0)
    val displayOrder: Int = 0
)

@Schema(description = "Элемент пула выпадения бустера")
data class DropPoolEntryRequest(
    @field:NotBlank
    @field:Size(max = 64)
    val cardId: String,
    val poolType: BoosterPoolType,
    @field:Min(1)
    val weight: Int,
    val enabled: Boolean = true
)

@Schema(description = "Полная замена дроп-пула бустера")
data class ReplaceDropPoolRequest(
    @field:Valid
    @field:Size(min = 1, max = 200)
    val entries: List<DropPoolEntryRequest>
)

@Schema(description = "Дроп-пул бустера")
data class DropPoolEntryResponse(
    val id: String,
    val cardId: String,
    val cardName: String?,
    val rarity: String?,
    val poolType: BoosterPoolType,
    val weight: Int,
    val enabled: Boolean
)

@Schema(description = "Бустер для админ-панели")
data class AdminBoosterResponse(
    val id: String,
    val name: String,
    val description: String?,
    val priceCoins: Int,
    val cardsPerPack: Int,
    val guaranteedCards: Int,
    val enabled: Boolean,
    val displayOrder: Int,
    val dropEntries: Int
)

@Schema(description = "Создание или обновление задания экосистемы")
data class UpsertEcosystemTaskRequest(
    @field:NotBlank
    @field:Size(max = 64)
    val id: String,
    @field:NotBlank
    @field:Size(max = 128)
    val title: String,
    @field:NotBlank
    @field:Size(max = 512)
    val description: String,
    @field:NotBlank
    @field:Size(max = 128)
    val actionLabel: String,
    @field:Min(1)
    val rewardCoins: Int,
    @field:Min(1)
    val targetProgress: Int,
    @field:Min(1)
    val simulationProgressStep: Int,
    val enabled: Boolean = true,
    @field:Min(0)
    val displayOrder: Int = 0
)

@Schema(description = "Задание экосистемы для админ-панели")
data class AdminEcosystemTaskResponse(
    val id: String,
    val title: String,
    val description: String,
    val actionLabel: String,
    val rewardCoins: Int,
    val targetProgress: Int,
    val simulationProgressStep: Int,
    val enabled: Boolean,
    val displayOrder: Int
)

