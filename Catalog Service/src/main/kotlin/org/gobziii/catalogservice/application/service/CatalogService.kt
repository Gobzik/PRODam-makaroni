package org.gobziii.catalogservice.application.service

import com.fasterxml.jackson.databind.ObjectMapper
import jakarta.transaction.Transactional
import org.gobziii.catalogservice.domain.model.CardRarity
import org.gobziii.catalogservice.domain.rules.BalanceRules
import org.gobziii.catalogservice.domain.rules.RarityRules
import org.gobziii.catalogservice.infrastructure.persistence.entity.BalancePatchEntity
import org.gobziii.catalogservice.infrastructure.persistence.entity.CardEntity
import org.gobziii.catalogservice.infrastructure.persistence.entity.CardVersionEntity
import org.gobziii.catalogservice.infrastructure.persistence.repository.BalancePatchJpaRepository
import org.gobziii.catalogservice.infrastructure.persistence.repository.CardJpaRepository
import org.gobziii.catalogservice.infrastructure.persistence.repository.CardSpecifications
import org.gobziii.catalogservice.infrastructure.persistence.repository.CardVersionJpaRepository
import org.gobziii.catalogservice.presentation.dto.CardResponse
import org.gobziii.catalogservice.presentation.dto.CreateCardRequest
import org.gobziii.catalogservice.presentation.dto.PatchCardRequest
import org.gobziii.catalogservice.presentation.exception.NotFoundException
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service

@Service
class CatalogService(
    private val cardRepository: CardJpaRepository,
    private val cardVersionRepository: CardVersionJpaRepository,
    private val balancePatchRepository: BalancePatchJpaRepository,
    private val cacheService: CatalogCacheService,
    private val objectMapper: ObjectMapper,
    private val balanceRules: BalanceRules,
    private val rarityRules: RarityRules
) {
    @Transactional
    fun createCard(request: CreateCardRequest): CardResponse {
        val cardId = request.id.trim()
        val cardCode = request.code.trim()
        if (cardRepository.existsById(cardId)) {
            throw IllegalArgumentException("Card with id $cardId already exists")
        }
        if (cardRepository.findByCode(cardCode) != null) {
            throw IllegalArgumentException("Card with code $cardCode already exists")
        }

        val card = CardEntity(
            id = cardId,
            code = cardCode,
            name = request.name.trim(),
            description = request.description.trim(),
            rarity = request.rarity,
            topPower = request.topPower,
            rightPower = request.rightPower,
            bottomPower = request.bottomPower,
            leftPower = request.leftPower,
            artworkUrl = request.artworkUrl?.trim()?.ifBlank { null }
        )
        validateCard(card)

        val saved = cardRepository.save(card)
        val snapshot = objectMapper.writeValueAsString(saved.toResponse())
        cardVersionRepository.save(
            CardVersionEntity(
                cardId = saved.id,
                version = saved.version,
                snapshot = snapshot
            )
        )

        val response = saved.toResponse()
        cacheService.evictByCardId(saved.id)
        cacheService.putCard(response)
        return response
    }

    @Transactional
    fun listCards(
        rarity: CardRarity?,
        query: String?,
        limit: Int,
        offset: Int
    ): List<CardResponse> {
        val cacheKey = "r=${rarity ?: "*"};q=${query ?: "*"};l=$limit;o=$offset"
        cacheService.getCards(cacheKey)?.let { return it }

        val page = offset / limit
        val spec = CardSpecifications.byFilters(rarity, query)
        val cards = cardRepository.findAll(
            spec,
            PageRequest.of(page, limit, Sort.by(Sort.Direction.ASC, "code"))
        ).content.map { it.toResponse() }

        cacheService.putCards(cacheKey, cards)
        return cards
    }

    @Transactional
    fun getCardById(cardId: String): CardResponse {
        cacheService.getCard(cardId)?.let { return it }

        val card = cardRepository.findById(cardId)
            .orElseThrow { NotFoundException("Card $cardId not found") }
            .toResponse()

        cacheService.putCard(card)
        return card
    }

    @Transactional
    fun patchCard(cardId: String, request: PatchCardRequest): CardResponse {
        val card = cardRepository.findForUpdateById(cardId)
            ?: throw NotFoundException("Card $cardId not found")

        applyPatch(card, request)
        validateCard(card)
        card.version += 1

        val saved = cardRepository.save(card)

        val patchPayload = objectMapper.writeValueAsString(request)
        balancePatchRepository.save(
            BalancePatchEntity(
                cardId = saved.id,
                authorId = request.authorId,
                reason = request.reason,
                patchPayload = patchPayload,
                appliedVersion = saved.version
            )
        )

        val snapshot = objectMapper.writeValueAsString(saved.toResponse())
        cardVersionRepository.save(
            CardVersionEntity(
                cardId = saved.id,
                version = saved.version,
                snapshot = snapshot
            )
        )

        val response = saved.toResponse()
        cacheService.evictByCardId(saved.id)
        cacheService.putCard(response)
        return response
    }

    private fun applyPatch(card: CardEntity, request: PatchCardRequest) {
        request.name?.let { card.name = it }
        request.description?.let { card.description = it }
        request.rarity?.let { card.rarity = it }
        request.topPower?.let { card.topPower = it }
        request.rightPower?.let { card.rightPower = it }
        request.bottomPower?.let { card.bottomPower = it }
        request.leftPower?.let { card.leftPower = it }
        request.artworkUrl?.let { card.artworkUrl = it }
    }

    private fun validateCard(card: CardEntity) {
        balanceRules.validateSides(card.topPower, card.rightPower, card.bottomPower, card.leftPower)
        rarityRules.validate(card.rarity, card.topPower, card.rightPower, card.bottomPower, card.leftPower)
    }

    private fun CardEntity.toResponse(): CardResponse {
        return CardResponse(
            id = id,
            code = code,
            name = name,
            description = description,
            rarity = rarity,
            topPower = topPower,
            rightPower = rightPower,
            bottomPower = bottomPower,
            leftPower = leftPower,
            artworkUrl = artworkUrl,
            version = version,
            updatedAt = updatedAt
        )
    }
}
