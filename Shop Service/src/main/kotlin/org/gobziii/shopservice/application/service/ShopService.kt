package org.gobziii.shopservice.application.service

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import org.gobziii.shopservice.domain.exception.ConflictException
import org.gobziii.shopservice.domain.exception.NotFoundException
import org.gobziii.shopservice.domain.exception.ValidationException
import org.gobziii.shopservice.domain.model.BoosterPoolType
import org.gobziii.shopservice.domain.service.BoosterRollService
import org.gobziii.shopservice.domain.service.WeightedEntry
import org.gobziii.shopservice.infrastructure.persistence.entity.BoosterPurchaseEntity
import org.gobziii.shopservice.infrastructure.persistence.entity.TaskClaimEntity
import org.gobziii.shopservice.infrastructure.persistence.entity.TaskProgressEntity
import org.gobziii.shopservice.infrastructure.persistence.repository.BoosterDropEntryJpaRepository
import org.gobziii.shopservice.infrastructure.persistence.repository.BoosterProductJpaRepository
import org.gobziii.shopservice.infrastructure.persistence.repository.BoosterPurchaseJpaRepository
import org.gobziii.shopservice.infrastructure.persistence.repository.EcosystemTaskJpaRepository
import org.gobziii.shopservice.infrastructure.persistence.repository.TaskClaimJpaRepository
import org.gobziii.shopservice.infrastructure.persistence.repository.TaskProgressJpaRepository
import org.gobziii.shopservice.infrastructure.service.CatalogCardDto
import org.gobziii.shopservice.infrastructure.service.CatalogClient
import org.gobziii.shopservice.infrastructure.service.InternalEconomyGrantedCardRequest
import org.gobziii.shopservice.infrastructure.service.InternalEconomyOperationRequest
import org.gobziii.shopservice.infrastructure.service.UserEconomyClient
import org.gobziii.shopservice.presentation.dto.DropPoolSummaryResponse
import org.gobziii.shopservice.presentation.dto.EcosystemTaskResponse
import org.gobziii.shopservice.presentation.dto.PurchaseBoosterResponse
import org.gobziii.shopservice.presentation.dto.ShopCardPreviewResponse
import org.gobziii.shopservice.presentation.dto.SimulateTaskResponse
import org.gobziii.shopservice.presentation.dto.StorefrontBoosterResponse
import org.gobziii.shopservice.presentation.dto.TaskClaimResponse
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.nio.charset.StandardCharsets
import java.time.Instant
import kotlin.math.absoluteValue
import kotlin.random.Random

@Service
@Transactional
class ShopService(
    private val boosterRepository: BoosterProductJpaRepository,
    private val boosterDropEntryRepository: BoosterDropEntryJpaRepository,
    private val purchaseRepository: BoosterPurchaseJpaRepository,
    private val taskRepository: EcosystemTaskJpaRepository,
    private val taskProgressRepository: TaskProgressJpaRepository,
    private val taskClaimRepository: TaskClaimJpaRepository,
    private val catalogClient: CatalogClient,
    private val userEconomyClient: UserEconomyClient,
    private val boosterRollService: BoosterRollService,
    private val objectMapper: ObjectMapper
) {
    fun getStorefront(): List<StorefrontBoosterResponse> {
        val boosters = boosterRepository.findAllByEnabledTrueOrderByDisplayOrderAscIdAsc()
        val entriesByBooster = boosters.associateWith { booster ->
            boosterDropEntryRepository.findAllByBoosterIdOrderByPoolTypeAscCardIdAsc(booster.id).filter { it.enabled }
        }
        val cardsById = catalogClient.fetchCardsByIds(
            entriesByBooster.values.flatten().map { it.cardId }.distinct()
        ).associateBy { it.id }

        return boosters.map { booster ->
            val entries = entriesByBooster[booster].orEmpty()
            StorefrontBoosterResponse(
                id = booster.id,
                name = booster.name,
                description = booster.description,
                priceCoins = booster.priceCoins,
                cardsPerPack = booster.cardsPerPack,
                guaranteedCards = booster.guaranteedCards,
                previewCards = entries.mapNotNull { cardsById[it.cardId] }.distinctBy { it.id }.take(5).map { it.toPreview() },
                dropPoolSummary = DropPoolSummaryResponse(
                    standardEntries = entries.count { it.poolType == BoosterPoolType.STANDARD },
                    guaranteedEntries = entries.count { it.poolType == BoosterPoolType.GUARANTEED }
                )
            )
        }
    }

    fun purchaseBooster(userId: String, authorizationHeader: String, requestId: String, boosterId: String): PurchaseBoosterResponse {
        purchaseRepository.findByRequestId(requestId)?.let { existing ->
            if (existing.userId != userId || existing.boosterId != boosterId) {
                throw ConflictException("Request id '$requestId' already used for another purchase")
            }
            return toPurchaseResponse(existing, authorizationHeader)
        }

        val booster = boosterRepository.findById(boosterId).orElseThrow { NotFoundException("Booster '$boosterId' not found") }
        if (!booster.enabled) {
            throw ValidationException("Booster '$boosterId' is not available for sale")
        }

        val poolEntries = boosterDropEntryRepository.findAllByBoosterIdOrderByPoolTypeAscCardIdAsc(boosterId).filter { it.enabled }
        val standardEntries = poolEntries.filter { it.poolType == BoosterPoolType.STANDARD }.map { WeightedEntry(it.cardId, it.weight) }
        val guaranteedEntries = poolEntries.filter { it.poolType == BoosterPoolType.GUARANTEED }.map { WeightedEntry(it.cardId, it.weight) }
        val random = Random(stableSeed("$userId|$boosterId|$requestId"))
        val rolledCardIds = boosterRollService.roll(
            cardsPerPack = booster.cardsPerPack,
            guaranteedCards = booster.guaranteedCards,
            standardEntries = standardEntries,
            guaranteedEntries = guaranteedEntries,
            random = random
        )
        val cardsById = requireCatalogCards(rolledCardIds)
        val grantedCounts = rolledCardIds.groupingBy { it }.eachCount().map { (cardId, quantity) ->
            InternalEconomyGrantedCardRequest(cardId = cardId, quantity = quantity)
        }
        val requestFingerprint = "$userId|$boosterId|${booster.priceCoins}|${rolledCardIds.joinToString(",")}" 
        userEconomyClient.applyOperation(
            authorizationHeader = authorizationHeader,
            request = InternalEconomyOperationRequest(
                operationId = purchaseOperationId(requestId),
                userId = userId,
                coinsDelta = -booster.priceCoins,
                cards = grantedCounts,
                requestFingerprint = requestFingerprint
            )
        ).also { economy ->
            val saved = purchaseRepository.save(
                BoosterPurchaseEntity(
                    requestId = requestId,
                    userId = userId,
                    boosterId = boosterId,
                    priceCoins = booster.priceCoins,
                    grantedCardsJson = objectMapper.writeValueAsString(rolledCardIds)
                )
            )
            return PurchaseBoosterResponse(
                purchaseId = saved.id,
                requestId = requestId,
                boosterId = booster.id,
                boosterName = booster.name,
                priceCoins = booster.priceCoins,
                remainingCoins = economy.coinsBalance,
                grantedCards = rolledCardIds.mapNotNull { cardsById[it] }.map { it.toPreview() },
                purchasedAt = saved.createdAt
            )
        }
    }

    fun getTasks(userId: String): List<EcosystemTaskResponse> {
        val tasks = taskRepository.findAllByEnabledTrueOrderByDisplayOrderAscIdAsc()
        val progressByTaskId = taskProgressRepository.findAllByUserId(userId).associateBy { it.taskId }
        return tasks.map { task -> task.toResponse(progressByTaskId[task.id]) }
    }

    fun simulateTask(userId: String, taskId: String): SimulateTaskResponse {
        val task = taskRepository.findById(taskId).orElseThrow { NotFoundException("Task '$taskId' not found") }
        if (!task.enabled) throw ValidationException("Task '$taskId' is disabled")

        val progress = taskProgressRepository.findForUpdate(userId, taskId)
            ?: TaskProgressEntity(id = progressId(userId, taskId), userId = userId, taskId = taskId)

        if (progress.claimedAt == null && progress.completedAt == null) {
            progress.currentProgress = (progress.currentProgress + task.simulationProgressStep).coerceAtMost(task.targetProgress)
            if (progress.currentProgress >= task.targetProgress) {
                progress.completedAt = Instant.now()
            }
            taskProgressRepository.save(progress)
        }

        return SimulateTaskResponse(task = task.toResponse(progress))
    }

    fun claimTask(userId: String, authorizationHeader: String, taskId: String, requestId: String): TaskClaimResponse {
        val task = taskRepository.findById(taskId).orElseThrow { NotFoundException("Task '$taskId' not found") }
        val progress = taskProgressRepository.findForUpdate(userId, taskId)
            ?: throw ValidationException("Task '$taskId' has no progress yet")
        if (progress.currentProgress < task.targetProgress || progress.completedAt == null) {
            throw ValidationException("Task '$taskId' is not completed yet")
        }

        val claimId = claimId(userId, taskId)
        val existingClaim = taskClaimRepository.findById(claimId).orElse(null)
        val economyRequest = InternalEconomyOperationRequest(
            operationId = claimOperationId(claimId),
            userId = userId,
            coinsDelta = task.rewardCoins,
            cards = emptyList(),
            requestFingerprint = "$userId|$taskId|${task.rewardCoins}"
        )
        val economy = userEconomyClient.applyOperation(authorizationHeader = authorizationHeader, request = economyRequest)

        val claim = existingClaim ?: taskClaimRepository.save(
            TaskClaimEntity(
                id = claimId,
                userId = userId,
                taskId = taskId,
                rewardCoins = task.rewardCoins,
                requestId = requestId
            )
        )
        if (progress.claimedAt == null) {
            progress.claimedAt = claim.claimedAt
            taskProgressRepository.save(progress)
        }

        return TaskClaimResponse(
            taskId = taskId,
            rewardCoins = claim.rewardCoins,
            coinsBalance = economy.coinsBalance,
            claimedAt = claim.claimedAt
        )
    }

    private fun toPurchaseResponse(entity: BoosterPurchaseEntity, authorizationHeader: String): PurchaseBoosterResponse {
        val cardIds: List<String> = objectMapper.readValue(entity.grantedCardsJson, object : TypeReference<List<String>>() {})
        val cardsById = requireCatalogCards(cardIds)
        val grantedCounts = cardIds.groupingBy { it }.eachCount().map { (cardId, quantity) ->
            InternalEconomyGrantedCardRequest(cardId = cardId, quantity = quantity)
        }
        val economy = userEconomyClient.applyOperation(
            authorizationHeader = authorizationHeader,
            request = InternalEconomyOperationRequest(
                operationId = purchaseOperationId(entity.requestId),
                userId = entity.userId,
                coinsDelta = -entity.priceCoins,
                cards = grantedCounts,
                requestFingerprint = "${entity.userId}|${entity.boosterId}|${entity.priceCoins}|${cardIds.joinToString(",")}"
            )
        )
        val boosterName = boosterRepository.findById(entity.boosterId).orElse(null)?.name ?: entity.boosterId
        return PurchaseBoosterResponse(
            purchaseId = entity.id,
            requestId = entity.requestId,
            boosterId = entity.boosterId,
            boosterName = boosterName,
            priceCoins = entity.priceCoins,
            remainingCoins = economy.coinsBalance,
            grantedCards = cardIds.mapNotNull { cardsById[it] }.map { it.toPreview() },
            purchasedAt = entity.createdAt
        )
    }

    private fun requireCatalogCards(cardIds: List<String>): Map<String, CatalogCardDto> {
        val cards = catalogClient.fetchCardsByIds(cardIds.distinct())
        val found = cards.associateBy { it.id }
        val missing = cardIds.distinct().filter { it !in found }
        if (missing.isNotEmpty()) {
            throw ValidationException("Cards not found in catalog: ${missing.joinToString(",")}")
        }
        return found
    }

    private fun stableSeed(value: String): Int {
        return value.toByteArray(StandardCharsets.UTF_8).fold(17) { acc, byte -> (acc * 31 + byte.toInt()).absoluteValue }
    }

    private fun purchaseOperationId(requestId: String) = "shop-purchase:$requestId"
    private fun claimOperationId(claimId: String) = "shop-task-claim:$claimId"

    private fun progressId(userId: String, taskId: String) = "$userId:$taskId"
    private fun claimId(userId: String, taskId: String) = "$userId:$taskId"

    private fun org.gobziii.shopservice.infrastructure.persistence.entity.EcosystemTaskEntity.toResponse(progress: TaskProgressEntity?) = EcosystemTaskResponse(
        id = id,
        title = title,
        description = description,
        actionLabel = actionLabel,
        rewardCoins = rewardCoins,
        targetProgress = targetProgress,
        currentProgress = progress?.currentProgress ?: 0,
        isCompleted = progress?.completedAt != null,
        isClaimed = progress?.claimedAt != null,
        canClaim = progress?.completedAt != null && progress.claimedAt == null
    )

    private fun CatalogCardDto.toPreview() = ShopCardPreviewResponse(
        id = id,
        name = name,
        rarity = rarity,
        topPower = topPower,
        rightPower = rightPower,
        bottomPower = bottomPower,
        leftPower = leftPower,
        artworkUrl = artworkUrl
    )
}

