package org.gobziii.serservice.application.service

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import org.gobziii.serservice.domain.exception.ConflictException
import org.gobziii.serservice.domain.exception.NotFoundException
import org.gobziii.serservice.domain.exception.ValidationException
import org.gobziii.serservice.infrastructure.persistence.entity.CardOwnershipEntity
import org.gobziii.serservice.infrastructure.persistence.entity.EconomyOperationEntity
import org.gobziii.serservice.infrastructure.persistence.repository.CardOwnershipJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.EconomyOperationJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.PlayerProgressJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.UserJpaRepository
import org.gobziii.serservice.presentation.dto.InternalEconomyOperationResponse
import org.gobziii.serservice.presentation.dto.InternalGrantedCardRequest
import org.gobziii.serservice.presentation.dto.InternalGrantedCardResponse
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class UserEconomyService(
    private val userRepository: UserJpaRepository,
    private val progressRepository: PlayerProgressJpaRepository,
    private val cardsRepository: CardOwnershipJpaRepository,
    private val operationRepository: EconomyOperationJpaRepository,
    private val objectMapper: ObjectMapper
) {
    fun applyOperation(
        operationId: String,
        userId: String,
        coinsDelta: Int,
        cards: List<InternalGrantedCardRequest>,
        requestFingerprint: String
    ): InternalEconomyOperationResponse {
        val existing = operationRepository.findById(operationId).orElse(null)
        if (existing != null) {
            if (existing.userId != userId || existing.requestFingerprint != requestFingerprint) {
                throw ConflictException("Operation '$operationId' already exists with another payload")
            }
            val granted = objectMapper.readValue(
                existing.grantedCardsJson,
                object : TypeReference<List<InternalGrantedCardResponse>>() {}
            )
            return InternalEconomyOperationResponse(
                operationId = existing.operationId,
                userId = existing.userId,
                coinsBalance = existing.resultingCoins,
                grantedCards = granted,
                applied = false
            )
        }

        userRepository.findById(userId).orElseThrow { NotFoundException("User not found") }
        val progress = progressRepository.findForUpdateByUserId(userId)
            ?: throw NotFoundException("Progress not found")

        val normalizedCards = cards
            .filter { it.quantity != 0 }
            .map {
                if (it.quantity < 0) throw ValidationException("Card quantity cannot be negative")
                if (it.cardId.isBlank()) throw ValidationException("Card id cannot be blank")
                InternalGrantedCardRequest(it.cardId.trim(), it.quantity)
            }

        val nextCoins = progress.coins + coinsDelta
        if (nextCoins < 0) {
            throw ValidationException("Insufficient coins")
        }

        progress.coins = nextCoins
        progressRepository.save(progress)

        normalizedCards
            .groupingBy { it.cardId }
            .fold(0) { acc, item -> acc + item.quantity }
            .forEach { (cardId, quantity) ->
                val ownership = cardsRepository.findFirstByUserIdAndCardId(userId, cardId)
                    ?: CardOwnershipEntity(userId = userId, cardId = cardId, quantity = 0)
                ownership.quantity += quantity
                cardsRepository.save(ownership)
            }

        val granted = normalizedCards
            .groupingBy { it.cardId }
            .fold(0) { acc, item -> acc + item.quantity }
            .map { (cardId, quantity) -> InternalGrantedCardResponse(cardId = cardId, quantity = quantity) }
            .sortedBy { it.cardId }

        operationRepository.save(
            EconomyOperationEntity(
                operationId = operationId,
                userId = userId,
                requestFingerprint = requestFingerprint,
                coinsDelta = coinsDelta,
                grantedCardsJson = objectMapper.writeValueAsString(granted),
                resultingCoins = nextCoins
            )
        )

        return InternalEconomyOperationResponse(
            operationId = operationId,
            userId = userId,
            coinsBalance = nextCoins,
            grantedCards = granted,
            applied = true
        )
    }
}

