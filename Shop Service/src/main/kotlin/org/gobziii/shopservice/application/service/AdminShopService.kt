package org.gobziii.shopservice.application.service

import org.gobziii.shopservice.domain.exception.NotFoundException
import org.gobziii.shopservice.domain.exception.ValidationException
import org.gobziii.shopservice.infrastructure.persistence.entity.BoosterDropEntryEntity
import org.gobziii.shopservice.infrastructure.persistence.entity.BoosterProductEntity
import org.gobziii.shopservice.infrastructure.persistence.entity.EcosystemTaskEntity
import org.gobziii.shopservice.domain.model.BoosterPoolType
import org.gobziii.shopservice.infrastructure.persistence.repository.BoosterDropEntryJpaRepository
import org.gobziii.shopservice.infrastructure.persistence.repository.BoosterProductJpaRepository
import org.gobziii.shopservice.infrastructure.persistence.repository.BoosterPurchaseJpaRepository
import org.gobziii.shopservice.infrastructure.persistence.repository.EcosystemTaskJpaRepository
import org.gobziii.shopservice.infrastructure.service.CatalogClient
import org.gobziii.shopservice.presentation.dto.AdminBoosterResponse
import org.gobziii.shopservice.presentation.dto.AdminEcosystemTaskResponse
import org.gobziii.shopservice.presentation.dto.DropPoolEntryResponse
import org.gobziii.shopservice.presentation.dto.ReplaceDropPoolRequest
import org.gobziii.shopservice.presentation.dto.UpsertBoosterRequest
import org.gobziii.shopservice.presentation.dto.UpsertEcosystemTaskRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
@Transactional
class AdminShopService(
    private val boosterRepository: BoosterProductJpaRepository,
    private val boosterDropEntryRepository: BoosterDropEntryJpaRepository,
    private val boosterPurchaseRepository: BoosterPurchaseJpaRepository,
    private val taskRepository: EcosystemTaskJpaRepository,
    private val catalogClient: CatalogClient
) {
    fun listBoosters(): List<AdminBoosterResponse> {
        val counts = boosterDropEntryRepository.findAll().groupingBy { it.boosterId }.eachCount()
        return boosterRepository.findAll()
            .sortedWith(compareBy<BoosterProductEntity> { it.displayOrder }.thenBy { it.id })
            .map { booster ->
                AdminBoosterResponse(
                    id = booster.id,
                    name = booster.name,
                    description = booster.description,
                    priceCoins = booster.priceCoins,
                    cardsPerPack = booster.cardsPerPack,
                    guaranteedCards = booster.guaranteedCards,
                    enabled = booster.enabled,
                    displayOrder = booster.displayOrder,
                    dropEntries = counts[booster.id] ?: 0
                )
            }
    }

    fun upsertBooster(request: UpsertBoosterRequest): AdminBoosterResponse {
        validateBoosterRequest(request)
        val requestedId = request.id?.trim().orEmpty()
        val booster = if (requestedId.isBlank()) {
            BoosterProductEntity(
                id = UUID.randomUUID().toString(),
                name = request.name.trim(),
                description = request.description?.trim()?.ifBlank { null },
                priceCoins = request.priceCoins,
                cardsPerPack = request.cardsPerPack,
                guaranteedCards = request.guaranteedCards,
                enabled = request.enabled,
                displayOrder = request.displayOrder
            )
        } else {
            boosterRepository.findById(requestedId).orElseThrow {
                NotFoundException("Booster '$requestedId' not found")
            }.apply {
                name = request.name.trim()
                description = request.description?.trim()?.ifBlank { null }
                priceCoins = request.priceCoins
                cardsPerPack = request.cardsPerPack
                guaranteedCards = request.guaranteedCards
                enabled = request.enabled
                displayOrder = request.displayOrder
            }
        }
        val saved = boosterRepository.save(booster)

        // На upsert полностью синхронизируем пул из cardIds бустера.
        boosterDropEntryRepository.deleteAllByBoosterId(saved.id)
        val normalizedCardIds = request.cardIds.map { it.trim() }
        val entries = buildList {
            normalizedCardIds.forEach { cardId ->
                add(
                    BoosterDropEntryEntity(
                        boosterId = saved.id,
                        cardId = cardId,
                        poolType = BoosterPoolType.STANDARD,
                        weight = 1,
                        enabled = true
                    )
                )
                if (request.guaranteedCards > 0) {
                    add(
                        BoosterDropEntryEntity(
                            boosterId = saved.id,
                            cardId = cardId,
                            poolType = BoosterPoolType.GUARANTEED,
                            weight = 1,
                            enabled = true
                        )
                    )
                }
            }
        }
        boosterDropEntryRepository.saveAll(entries)

        return AdminBoosterResponse(
            id = saved.id,
            name = saved.name,
            description = saved.description,
            priceCoins = saved.priceCoins,
            cardsPerPack = saved.cardsPerPack,
            guaranteedCards = saved.guaranteedCards,
            enabled = saved.enabled,
            displayOrder = saved.displayOrder,
            dropEntries = boosterDropEntryRepository.findAllByBoosterIdOrderByPoolTypeAscCardIdAsc(saved.id).size
        )
    }

    fun deleteBooster(boosterId: String) {
        val booster = boosterRepository.findById(boosterId).orElseThrow { NotFoundException("Booster '$boosterId' not found") }
        if (boosterPurchaseRepository.findAllByBoosterId(boosterId).isNotEmpty()) {
            throw ValidationException("Booster '$boosterId' has purchases and cannot be deleted")
        }
        boosterRepository.delete(booster)
    }

    fun replaceDropPool(boosterId: String, request: ReplaceDropPoolRequest): List<DropPoolEntryResponse> {
        val booster = boosterRepository.findById(boosterId).orElseThrow { NotFoundException("Booster '$boosterId' not found") }
        validateDropPool(booster, request)

        boosterDropEntryRepository.deleteAllByBoosterId(boosterId)
        val saved = boosterDropEntryRepository.saveAll(
            request.entries.map {
                BoosterDropEntryEntity(
                    boosterId = boosterId,
                    cardId = it.cardId.trim(),
                    poolType = it.poolType,
                    weight = it.weight,
                    enabled = it.enabled
                )
            }
        )
        return enrichDropEntries(saved)
    }

    fun getDropPool(boosterId: String): List<DropPoolEntryResponse> {
        boosterRepository.findById(boosterId).orElseThrow { NotFoundException("Booster '$boosterId' not found") }
        return enrichDropEntries(boosterDropEntryRepository.findAllByBoosterIdOrderByPoolTypeAscCardIdAsc(boosterId))
    }

    fun listTasks(): List<AdminEcosystemTaskResponse> {
        return taskRepository.findAll()
            .sortedWith(compareBy<EcosystemTaskEntity> { it.displayOrder }.thenBy { it.id })
            .map { it.toAdminResponse() }
    }

    fun upsertTask(request: UpsertEcosystemTaskRequest): AdminEcosystemTaskResponse {
        validateTaskRequest(request)
        val requestedId = request.id?.trim().orEmpty()
        val task = if (requestedId.isBlank()) {
            EcosystemTaskEntity(
                id = UUID.randomUUID().toString(),
                title = request.title.trim(),
                description = request.description.trim(),
                actionLabel = request.actionLabel.trim(),
                rewardCoins = request.rewardCoins,
                targetProgress = request.targetProgress,
                simulationProgressStep = request.simulationProgressStep,
                enabled = request.enabled,
                displayOrder = request.displayOrder
            )
        } else {
            taskRepository.findById(requestedId).orElseThrow {
                NotFoundException("Task '$requestedId' not found")
            }.apply {
                title = request.title.trim()
                description = request.description.trim()
                actionLabel = request.actionLabel.trim()
                rewardCoins = request.rewardCoins
                targetProgress = request.targetProgress
                simulationProgressStep = request.simulationProgressStep
                enabled = request.enabled
                displayOrder = request.displayOrder
            }
        }
        return taskRepository.save(task).toAdminResponse()
    }

    private fun validateBoosterRequest(request: UpsertBoosterRequest) {
        if (request.guaranteedCards > request.cardsPerPack) {
            throw ValidationException("guaranteedCards cannot exceed cardsPerPack")
        }

        val normalizedCardIds = request.cardIds.map { it.trim() }
        if (normalizedCardIds.any { it.isBlank() }) {
            throw ValidationException("cardIds must not contain blank values")
        }
        if (normalizedCardIds.distinct().size != normalizedCardIds.size) {
            throw ValidationException("Booster cardIds must not contain duplicates")
        }
        if (request.cardsPerPack > normalizedCardIds.size) {
            throw ValidationException("cardsPerPack cannot exceed number of cards configured in booster")
        }

        val existingIds = catalogClient.fetchCardsByIds(normalizedCardIds).map { it.id }.toSet()
        val missing = normalizedCardIds.filter { it !in existingIds }
        if (missing.isNotEmpty()) {
            throw ValidationException("Cards not found in catalog: ${missing.joinToString(",")}")
        }
    }

    private fun validateDropPool(booster: BoosterProductEntity, request: ReplaceDropPoolRequest) {
        val ids = request.entries.map { it.cardId.trim() }.distinct()
        val existingIds = catalogClient.fetchCardsByIds(ids).map { it.id }.toSet()
        val missing = ids.filter { it !in existingIds }
        if (missing.isNotEmpty()) {
            throw ValidationException("Cards not found in catalog: ${missing.joinToString(",")}")
        }

        val standardCount = request.entries.count { it.enabled && it.poolType.name == "STANDARD" }
        val guaranteedCount = request.entries.count { it.enabled && it.poolType.name == "GUARANTEED" }
        if (booster.cardsPerPack > booster.guaranteedCards && standardCount == 0) {
            throw ValidationException("Standard drop pool cannot be empty")
        }
        if (booster.guaranteedCards > 0 && guaranteedCount == 0) {
            throw ValidationException("Guaranteed drop pool cannot be empty when booster has guaranteedCards > 0")
        }
    }

    private fun validateTaskRequest(request: UpsertEcosystemTaskRequest) {
        if (request.simulationProgressStep > request.targetProgress) {
            throw ValidationException("simulationProgressStep cannot exceed targetProgress")
        }
    }

    private fun enrichDropEntries(entries: List<BoosterDropEntryEntity>): List<DropPoolEntryResponse> {
        val cards = catalogClient.fetchCardsByIds(entries.map { it.cardId }.distinct()).associateBy { it.id }
        return entries.map {
            val card = cards[it.cardId]
            DropPoolEntryResponse(
                id = it.id,
                cardId = it.cardId,
                cardName = card?.name,
                rarity = card?.rarity,
                poolType = it.poolType,
                weight = it.weight,
                enabled = it.enabled
            )
        }
    }

    private fun EcosystemTaskEntity.toAdminResponse() = AdminEcosystemTaskResponse(
        id = id,
        title = title,
        description = description,
        actionLabel = actionLabel,
        rewardCoins = rewardCoins,
        targetProgress = targetProgress,
        simulationProgressStep = simulationProgressStep,
        enabled = enabled,
        displayOrder = displayOrder
    )
}

