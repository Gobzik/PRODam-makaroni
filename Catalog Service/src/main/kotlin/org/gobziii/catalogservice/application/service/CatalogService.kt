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
import org.springframework.web.multipart.MultipartFile
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service

@Service
class CatalogService(
    private val cardRepository: CardJpaRepository,
    private val cardVersionRepository: CardVersionJpaRepository,
    private val balancePatchRepository: BalancePatchJpaRepository,
    private val cacheService: CatalogCacheService,
    private val artworkStorageService: CardArtworkStorageService,
    private val presignedUrlService: CardPresignedUrlService,
    private val objectMapper: ObjectMapper,
    private val balanceRules: BalanceRules,
    private val rarityRules: RarityRules
) {
    @Transactional
    fun createCard(request: CreateCardRequest): CardResponse {
        val cardId = request.id.trim()
        if (cardRepository.existsById(cardId)) {
            throw IllegalArgumentException("Card with id '$cardId' already exists")
        }

        val card = CardEntity(
            id = cardId,
            name = request.name.trim(),
            rarity = request.rarity,
            topPower = request.topPower,
            rightPower = request.rightPower,
            bottomPower = request.bottomPower,
            leftPower = request.leftPower,
            artworkUrl = request.artworkUrl?.trim()?.ifBlank { null },
            element = request.element?.trim()?.uppercase()?.ifBlank { null }
        )
        validateCard(card)

        val saved = cardRepository.save(card)
        cardVersionRepository.save(CardVersionEntity(
            cardId = saved.id,
            version = saved.version,
            snapshot = objectMapper.writeValueAsString(saved.toResponse())
        ))

        val response = saved.toResponse()
        cacheService.evictByCardId(saved.id)
        cacheService.putCard(response)
        return response
    }

    @Transactional
    fun listCards(rarity: CardRarity?, query: String?, limit: Int, offset: Int): List<CardResponse> {
        val cacheKey = "r=${rarity ?: "*"};q=${query ?: "*"};l=$limit;o=$offset"
        cacheService.getCards(cacheKey)?.let { return it }

        val page = offset / limit
        val cards = cardRepository.findAll(
            CardSpecifications.byFilters(rarity, query),
            PageRequest.of(page, limit, Sort.by(Sort.Direction.ASC, "id"))
        ).content.map { it.toResponse() }

        cacheService.putCards(cacheKey, cards)
        return cards
    }

    @Transactional
    fun getCardById(cardId: String): CardResponse {
        cacheService.getCard(cardId)?.let { return it }
        val card = cardRepository.findById(cardId)
            .orElseThrow { NotFoundException("Card '$cardId' not found") }
            .toResponse()
        cacheService.putCard(card)
        return card
    }

    @Transactional
    fun patchCard(cardId: String, request: PatchCardRequest): CardResponse {
        val card = cardRepository.findForUpdateById(cardId)
            ?: throw NotFoundException("Card '$cardId' not found")

        request.name?.let { card.name = it }
        request.rarity?.let { card.rarity = it }
        request.topPower?.let { card.topPower = it }
        request.rightPower?.let { card.rightPower = it }
        request.bottomPower?.let { card.bottomPower = it }
        request.leftPower?.let { card.leftPower = it }
        request.artworkUrl?.let {
            val previousObjectKey = card.artworkObjectKey
            card.artworkUrl = it.trim().ifBlank { null }
            card.artworkObjectKey = null
            artworkStorageService.delete(previousObjectKey)
        }
        request.element?.let { card.element = it.trim().uppercase().ifBlank { null } }

        validateCard(card)
        card.version += 1
        val saved = cardRepository.save(card)

        balancePatchRepository.save(BalancePatchEntity(
            cardId = saved.id,
            authorId = request.authorId,
            reason = request.reason,
            patchPayload = objectMapper.writeValueAsString(request),
            appliedVersion = saved.version
        ))
        cardVersionRepository.save(CardVersionEntity(
            cardId = saved.id,
            version = saved.version,
            snapshot = objectMapper.writeValueAsString(saved.toResponse())
        ))

        val response = saved.toResponse()
        cacheService.evictByCardId(saved.id)
        cacheService.putCard(response)
        return response
    }

    @Transactional
    fun uploadCardArtwork(cardId: String, file: MultipartFile): CardResponse {
        val card = cardRepository.findForUpdateById(cardId)
            ?: throw NotFoundException("Card '$cardId' not found")

        val previousObjectKey = card.artworkObjectKey
        val uploaded = artworkStorageService.upload(card.id, file)

        card.artworkObjectKey = uploaded.objectKey
        card.artworkUrl = uploaded.publicUrl
        card.version += 1
        val saved = cardRepository.save(card)

        cardVersionRepository.save(CardVersionEntity(
            cardId = saved.id,
            version = saved.version,
            snapshot = objectMapper.writeValueAsString(saved.toResponse())
        ))

        if (previousObjectKey != null && previousObjectKey != uploaded.objectKey) {
            artworkStorageService.delete(previousObjectKey)
        }

        val response = saved.toResponse()
        cacheService.evictByCardId(saved.id)
        cacheService.putCard(response)
        return response
    }

    @Transactional
    fun deleteCard(cardId: String) {
        val normalizedId = cardId.trim()
        if (normalizedId.isBlank()) {
            throw IllegalArgumentException("cardId must not be blank")
        }

        val card = cardRepository.findById(normalizedId)
            .orElseThrow { NotFoundException("Card '$normalizedId' not found") }

        artworkStorageService.delete(card.artworkObjectKey)
        cardRepository.delete(card)
        cacheService.evictByCardId(normalizedId)
    }

    @Transactional
    fun getCardsByIds(ids: List<String>): List<CardResponse> {
        if (ids.isEmpty()) return emptyList()
        return cardRepository.findAllById(ids).map { it.toResponse() }
    }

    private fun validateCard(card: CardEntity) {
        balanceRules.validateSides(card.topPower, card.rightPower, card.bottomPower, card.leftPower)
        rarityRules.validate(card.rarity, card.topPower, card.rightPower, card.bottomPower, card.leftPower)
    }

    private fun CardEntity.toResponse() = CardResponse(
        id = id,
        name = name,
        rarity = rarity,
        topPower = topPower,
        rightPower = rightPower,
        bottomPower = bottomPower,
        leftPower = leftPower,
        artworkUrl = presignedUrlService.toPresignedUrlIfEnabled(artworkUrl),
        element = element
    )
}
