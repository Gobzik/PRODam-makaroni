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

@Schema(
    description = "Создание или обновление бустера. Для создания не передавайте `id` — сервис сгенерирует UUID. Для обновления передайте `id` существующего бустера."
)
data class UpsertBoosterRequest(
    @field:Schema(
        description = "ID бустера для обновления. Для создания поле нужно пропустить или передать null.",
        nullable = true,
        example = "8f4e4d2b-9800-4a0d-a65b-7169bb5d59c2"
    )
    @field:Size(max = 64)
    val id: String? = null,
    @field:Schema(description = "Название бустера", example = "Стартовый бустер")
    @field:NotBlank
    @field:Size(max = 128)
    val name: String,
    @field:Schema(description = "Описание бустера", nullable = true, example = "Базовый набор карт для новичков")
    @field:Size(max = 512)
    val description: String? = null,
    @field:Schema(description = "Цена бустера в монетах", example = "100")
    @field:Min(0)
    val priceCoins: Int,
    @field:Schema(description = "Количество карт в бустере", example = "5")
    @field:Min(1)
    val cardsPerPack: Int,
    @field:Schema(description = "Список карт, которые входят в бустер", example = "[\"CARD_001\",\"CARD_002\",\"CARD_003\"]")
    @field:Size(min = 1, max = 200)
    val cardIds: List<@NotBlank @Size(max = 64) String>,
    @field:Schema(description = "Количество гарантированных карт из guaranteed пула", example = "1")
    @field:Min(0)
    val guaranteedCards: Int = 0,
    @field:Schema(description = "Показывать ли бустер в магазине", example = "true")
    val enabled: Boolean = true,
    @field:Schema(description = "Порядок отображения на витрине", example = "0")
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

@Schema(
    description = "Создание или обновление задания экосистемы. Для создания не передавайте `id` — сервис сгенерирует UUID. Для обновления передайте `id` существующего задания."
)
data class UpsertEcosystemTaskRequest(
    @field:Schema(
        description = "ID задания для обновления. Для создания поле нужно пропустить или передать null.",
        nullable = true,
        example = "f84cc2c7-0d77-4e76-a2f8-4e8f0cfbf1b3"
    )
    @field:Size(max = 64)
    val id: String? = null,
    @field:Schema(description = "Заголовок задания", example = "Зайти в сервис 2ГИС")
    @field:NotBlank
    @field:Size(max = 128)
    val title: String,
    @field:Schema(description = "Описание задания", example = "Откройте приложение 2ГИС и найдите любую организацию")
    @field:NotBlank
    @field:Size(max = 512)
    val description: String,
    @field:Schema(description = "Текст кнопки действия", example = "Открыть 2ГИС")
    @field:NotBlank
    @field:Size(max = 128)
    val actionLabel: String,
    @field:Schema(description = "Награда в монетах", example = "25")
    @field:Min(1)
    val rewardCoins: Int,
    @field:Schema(description = "Сколько прогресса нужно до completion", example = "3")
    @field:Min(1)
    val targetProgress: Int,
    @field:Schema(description = "Сколько прогресса дает один simulate вызов", example = "1")
    @field:Min(1)
    val simulationProgressStep: Int,
    @field:Schema(description = "Включено ли задание", example = "true")
    val enabled: Boolean = true,
    @field:Schema(description = "Порядок отображения задания", example = "0")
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

@Schema(
    name = "CreateBoosterRequest",
    description = "Схема создания бустера: `id` не передается, сервис генерирует UUID."
)
data class CreateBoosterRequestDoc(
    @field:Schema(example = "Стартовый бустер")
    val name: String,
    @field:Schema(nullable = true, example = "Базовый набор для новых игроков")
    val description: String? = null,
    @field:Schema(example = "100")
    val priceCoins: Int,
    @field:Schema(example = "5")
    val cardsPerPack: Int,
    @field:Schema(example = "[\"CARD_001\",\"CARD_002\",\"CARD_003\",\"CARD_004\",\"CARD_005\"]")
    val cardIds: List<String>,
    @field:Schema(example = "1")
    val guaranteedCards: Int = 0,
    @field:Schema(example = "true")
    val enabled: Boolean = true,
    @field:Schema(example = "0")
    val displayOrder: Int = 0
)

@Schema(
    name = "UpdateBoosterRequest",
    description = "Схема обновления бустера: `id` обязателен и должен указывать на существующий бустер."
)
data class UpdateBoosterRequestDoc(
    @field:Schema(example = "8f4e4d2b-9800-4a0d-a65b-7169bb5d59c2")
    val id: String,
    @field:Schema(example = "Стартовый бустер+")
    val name: String,
    @field:Schema(nullable = true, example = "Обновленное описание")
    val description: String? = null,
    @field:Schema(example = "150")
    val priceCoins: Int,
    @field:Schema(example = "5")
    val cardsPerPack: Int,
    @field:Schema(example = "[\"CARD_001\",\"CARD_002\",\"CARD_003\",\"CARD_004\",\"CARD_005\"]")
    val cardIds: List<String>,
    @field:Schema(example = "1")
    val guaranteedCards: Int = 0,
    @field:Schema(example = "true")
    val enabled: Boolean = true,
    @field:Schema(example = "0")
    val displayOrder: Int = 0
)

@Schema(
    name = "CreateEcosystemTaskRequest",
    description = "Схема создания задания: `id` не передается, сервис генерирует UUID."
)
data class CreateEcosystemTaskRequestDoc(
    @field:Schema(example = "Открыть Яндекс Go")
    val title: String,
    @field:Schema(example = "Откройте приложение Яндекс Go")
    val description: String,
    @field:Schema(example = "Открыть")
    val actionLabel: String,
    @field:Schema(example = "20")
    val rewardCoins: Int,
    @field:Schema(example = "1")
    val targetProgress: Int,
    @field:Schema(example = "1")
    val simulationProgressStep: Int,
    @field:Schema(example = "true")
    val enabled: Boolean = true,
    @field:Schema(example = "0")
    val displayOrder: Int = 0
)

@Schema(
    name = "UpdateEcosystemTaskRequest",
    description = "Схема обновления задания: `id` обязателен и должен указывать на существующее задание."
)
data class UpdateEcosystemTaskRequestDoc(
    @field:Schema(example = "f84cc2c7-0d77-4e76-a2f8-4e8f0cfbf1b3")
    val id: String,
    @field:Schema(example = "Открыть Яндекс Go+")
    val title: String,
    @field:Schema(example = "Откройте приложение Яндекс Go и постройте маршрут")
    val description: String,
    @field:Schema(example = "Построить маршрут")
    val actionLabel: String,
    @field:Schema(example = "30")
    val rewardCoins: Int,
    @field:Schema(example = "2")
    val targetProgress: Int,
    @field:Schema(example = "1")
    val simulationProgressStep: Int,
    @field:Schema(example = "true")
    val enabled: Boolean = true,
    @field:Schema(example = "0")
    val displayOrder: Int = 0
)

