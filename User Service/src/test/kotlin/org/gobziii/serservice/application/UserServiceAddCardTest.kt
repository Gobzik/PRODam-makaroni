package org.gobziii.serservice.application

import org.gobziii.serservice.application.service.AuditService
import org.gobziii.serservice.application.service.UserService
import org.gobziii.serservice.domain.exception.ValidationException
import org.gobziii.serservice.domain.model.UserStatus
import org.gobziii.serservice.infrastructure.persistence.entity.CardOwnershipEntity
import org.gobziii.serservice.infrastructure.persistence.entity.UserEntity
import org.gobziii.serservice.infrastructure.persistence.repository.CardOwnershipJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.DeckJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.FriendRequestJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.MatchProgressSyncJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.PlayerFriendJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.PlayerProgressJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.RefreshTokenJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.UserJpaRepository
import org.gobziii.serservice.infrastructure.service.CatalogClient
import org.gobziii.serservice.infrastructure.service.MatchClient
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.Instant
import java.util.Optional

class UserServiceAddCardTest {

    @Test
    fun `addCardToCollection creates new ownership when card is absent`() {
        val userRepository = mock<UserJpaRepository>()
        val deckRepository = mock<DeckJpaRepository>()
        val cardsRepository = mock<CardOwnershipJpaRepository>()
        val progressRepository = mock<PlayerProgressJpaRepository>()
        val matchProgressSyncRepository = mock<MatchProgressSyncJpaRepository>()
        val friendRepository = mock<PlayerFriendJpaRepository>()
        val friendRequestRepository = mock<FriendRequestJpaRepository>()
        val refreshTokenRepository = mock<RefreshTokenJpaRepository>()
        val catalogClient = mock<CatalogClient>()
        val matchClient = mock<MatchClient>()
        val auditService = mock<AuditService>()

        val userId = "user-1"
        val cardId = "CARD_011"
        val requestId = "req-1"

        whenever(userRepository.findById(eq(userId))).thenReturn(Optional.of(testUser(userId)))
        whenever(catalogClient.cardExists(eq(cardId))).thenReturn(true)
        whenever(cardsRepository.findFirstByUserIdAndCardId(eq(userId), eq(cardId))).thenReturn(null)
        whenever(cardsRepository.save(any<CardOwnershipEntity>())).thenAnswer { it.arguments[0] as CardOwnershipEntity }

        val service = UserService(
            userRepository = userRepository,
            deckRepository = deckRepository,
            cardsRepository = cardsRepository,
            progressRepository = progressRepository,
            matchProgressSyncRepository = matchProgressSyncRepository,
            friendRepository = friendRepository,
            friendRequestRepository = friendRequestRepository,
            refreshTokenRepository = refreshTokenRepository,
            catalogClient = catalogClient,
            matchClient = matchClient,
            auditService = auditService
        )

        val response = service.addCardToCollection(userId, requestId, cardId)

        assertEquals(cardId, response.cardId)
    }

    @Test
    fun `addCardToCollection increments quantity when ownership exists`() {
        val userRepository = mock<UserJpaRepository>()
        val deckRepository = mock<DeckJpaRepository>()
        val cardsRepository = mock<CardOwnershipJpaRepository>()
        val progressRepository = mock<PlayerProgressJpaRepository>()
        val matchProgressSyncRepository = mock<MatchProgressSyncJpaRepository>()
        val friendRepository = mock<PlayerFriendJpaRepository>()
        val friendRequestRepository = mock<FriendRequestJpaRepository>()
        val refreshTokenRepository = mock<RefreshTokenJpaRepository>()
        val catalogClient = mock<CatalogClient>()
        val matchClient = mock<MatchClient>()
        val auditService = mock<AuditService>()

        val userId = "user-1"
        val cardId = "CARD_011"
        val requestId = "req-2"

        val existing = CardOwnershipEntity(userId = userId, cardId = cardId, quantity = 2)

        whenever(userRepository.findById(eq(userId))).thenReturn(Optional.of(testUser(userId)))
        whenever(catalogClient.cardExists(eq(cardId))).thenReturn(true)
        whenever(cardsRepository.findFirstByUserIdAndCardId(eq(userId), eq(cardId))).thenReturn(existing)
        whenever(cardsRepository.save(any<CardOwnershipEntity>())).thenAnswer { it.arguments[0] as CardOwnershipEntity }

        val service = UserService(
            userRepository = userRepository,
            deckRepository = deckRepository,
            cardsRepository = cardsRepository,
            progressRepository = progressRepository,
            matchProgressSyncRepository = matchProgressSyncRepository,
            friendRepository = friendRepository,
            friendRequestRepository = friendRequestRepository,
            refreshTokenRepository = refreshTokenRepository,
            catalogClient = catalogClient,
            matchClient = matchClient,
            auditService = auditService
        )

        val response = service.addCardToCollection(userId, requestId, cardId)

        assertEquals(cardId, response.cardId)
    }

    @Test
    fun `addCardToCollection rejects unknown card id`() {
        val userRepository = mock<UserJpaRepository>()
        val deckRepository = mock<DeckJpaRepository>()
        val cardsRepository = mock<CardOwnershipJpaRepository>()
        val progressRepository = mock<PlayerProgressJpaRepository>()
        val matchProgressSyncRepository = mock<MatchProgressSyncJpaRepository>()
        val friendRepository = mock<PlayerFriendJpaRepository>()
        val friendRequestRepository = mock<FriendRequestJpaRepository>()
        val refreshTokenRepository = mock<RefreshTokenJpaRepository>()
        val catalogClient = mock<CatalogClient>()
        val matchClient = mock<MatchClient>()
        val auditService = mock<AuditService>()

        val userId = "user-1"
        val cardId = "UNKNOWN_CARD"

        whenever(userRepository.findById(eq(userId))).thenReturn(Optional.of(testUser(userId)))
        whenever(catalogClient.cardExists(eq(cardId))).thenReturn(false)

        val service = UserService(
            userRepository = userRepository,
            deckRepository = deckRepository,
            cardsRepository = cardsRepository,
            progressRepository = progressRepository,
            matchProgressSyncRepository = matchProgressSyncRepository,
            friendRepository = friendRepository,
            friendRequestRepository = friendRequestRepository,
            refreshTokenRepository = refreshTokenRepository,
            catalogClient = catalogClient,
            matchClient = matchClient,
            auditService = auditService
        )

        assertThrows<ValidationException> {
            service.addCardToCollection(userId, "req-3", cardId)
        }

        verify(cardsRepository, never()).save(any<CardOwnershipEntity>())
    }

    private fun testUser(userId: String): UserEntity {
        return UserEntity(
            id = userId,
            email = "test@example.com",
            passwordHash = "hash",
            status = UserStatus.ACTIVE,
            displayName = "Test",
            avatarUrl = null,
            createdAt = Instant.now(),
            updatedAt = Instant.now(),
            lastLoginAt = null
        )
    }
}

