package org.gobziii.serservice.application.service

import org.gobziii.serservice.domain.exception.NotFoundException
import org.gobziii.serservice.infrastructure.persistence.entity.DeckEntity
import org.gobziii.serservice.infrastructure.persistence.repository.CardOwnershipJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.DeckJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.PlayerProgressJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.UserJpaRepository
import org.gobziii.serservice.presentation.dto.CardOwnershipResponse
import org.gobziii.serservice.presentation.dto.DeckResponse
import org.gobziii.serservice.presentation.dto.ProfileResponse
import org.gobziii.serservice.presentation.dto.ProgressResponse
import org.gobziii.serservice.presentation.dto.UpdateProfileRequest
import org.gobziii.serservice.presentation.dto.UpsertDeckRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class UserService(
    private val userRepository: UserJpaRepository,
    private val deckRepository: DeckJpaRepository,
    private val cardsRepository: CardOwnershipJpaRepository,
    private val progressRepository: PlayerProgressJpaRepository,
    private val auditService: AuditService
) {
    fun getProfile(userId: String): ProfileResponse {
        val user = userRepository.findById(userId).orElseThrow { NotFoundException("User not found") }
        return ProfileResponse(user.id, user.phoneE164, user.displayName, user.avatarUrl, user.status)
    }

    fun updateProfile(userId: String, requestId: String, request: UpdateProfileRequest): ProfileResponse {
        val user = userRepository.findById(userId).orElseThrow { NotFoundException("User not found") }
        request.displayName?.let { user.displayName = it }
        request.avatarUrl?.let { user.avatarUrl = it }
        userRepository.save(user)

        auditService.write(userId, requestId, "PROFILE_UPDATED", mapOf("displayName" to user.displayName, "avatarUrl" to user.avatarUrl))
        return getProfile(userId)
    }

    fun getCards(userId: String): List<CardOwnershipResponse> {
        return cardsRepository.findByUserId(userId).map { CardOwnershipResponse(it.cardId, it.quantity) }
    }

    fun getProgress(userId: String): ProgressResponse {
        val progress = progressRepository.findById(userId).orElseThrow { NotFoundException("Progress not found") }
        return ProgressResponse(progress.rating, progress.level, progress.experience, progress.updatedAt)
    }

    fun getDecks(userId: String): List<DeckResponse> {
        return deckRepository.findByUserId(userId).map { it.toResponse() }
    }

    fun createDeck(userId: String, requestId: String, request: UpsertDeckRequest): DeckResponse {
        val created = deckRepository.save(
            DeckEntity(
                userId = userId,
                name = request.name,
                cardIds = request.cardIds.joinToString(","),
                isActive = false
            )
        )
        auditService.write(userId, requestId, "DECK_CREATED", mapOf("deckId" to created.id))
        return created.toResponse()
    }

    fun updateDeck(userId: String, deckId: String, requestId: String, request: UpsertDeckRequest): DeckResponse {
        val deck = deckRepository.findById(deckId).orElseThrow { NotFoundException("Deck not found") }
        if (deck.userId != userId) throw NotFoundException("Deck not found")

        deck.name = request.name
        deck.cardIds = request.cardIds.joinToString(",")
        val updated = deckRepository.save(deck)

        auditService.write(userId, requestId, "DECK_UPDATED", mapOf("deckId" to updated.id))
        return updated.toResponse()
    }

    fun activateDeck(userId: String, deckId: String, requestId: String): DeckResponse {
        val decks = deckRepository.findByUserId(userId)
        val target = decks.firstOrNull { it.id == deckId } ?: throw NotFoundException("Deck not found")

        decks.forEach { it.isActive = it.id == deckId }
        deckRepository.saveAll(decks)

        auditService.write(userId, requestId, "DECK_ACTIVATED", mapOf("deckId" to target.id))
        return target.toResponse()
    }

    private fun DeckEntity.toResponse(): DeckResponse {
        return DeckResponse(
            id = id,
            name = name,
            cardIds = cardIds.split(",").filter { it.isNotBlank() },
            isActive = isActive
        )
    }
}

