package org.gobziii.serservice.application

import org.gobziii.serservice.application.service.AuditService
import org.gobziii.serservice.application.service.UserService
import org.gobziii.serservice.domain.model.UserStatus
import org.gobziii.serservice.infrastructure.persistence.entity.CardOwnershipEntity
import org.gobziii.serservice.infrastructure.persistence.entity.DeckEntity
import org.gobziii.serservice.infrastructure.persistence.entity.PlayerProgressEntity
import org.gobziii.serservice.infrastructure.persistence.entity.UserEntity
import org.gobziii.serservice.infrastructure.persistence.repository.CardOwnershipJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.DeckJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.FriendRequestJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.MatchProgressSyncJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.PlayerFriendJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.PlayerProgressJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.RefreshTokenJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.UserJpaRepository
import org.gobziii.serservice.infrastructure.service.CatalogCardDto
import org.gobziii.serservice.infrastructure.service.CatalogClient
import org.gobziii.serservice.infrastructure.service.MatchClient
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.time.Instant
import java.util.Optional

class UserServiceFriendMatchContextTest {

    @Test
    fun `buildInternalFriendMatchContext returns both decks and mmr`() {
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

        val challengerId = "user-1"
        val friendId = "user-2"

        whenever(userRepository.findById(eq(challengerId))).thenReturn(Optional.of(testUser(challengerId)))
        whenever(userRepository.findById(eq(friendId))).thenReturn(Optional.of(testUser(friendId)))
        whenever(friendRepository.existsByPlayerIdAndFriendId(eq(challengerId), eq(friendId))).thenReturn(true)

        whenever(deckRepository.findByUserId(eq(challengerId))).thenReturn(
            listOf(DeckEntity(userId = challengerId, name = "deck-1", cardIds = "CARD_001,CARD_002,CARD_003,CARD_004,CARD_005", isActive = true))
        )
        whenever(deckRepository.findByUserId(eq(friendId))).thenReturn(
            listOf(DeckEntity(userId = friendId, name = "deck-2", cardIds = "CARD_006,CARD_007,CARD_008,CARD_009,CARD_010", isActive = true))
        )

        whenever(cardsRepository.findByUserId(eq(challengerId))).thenReturn(
            listOf(
                CardOwnershipEntity(userId = challengerId, cardId = "CARD_001", quantity = 1),
                CardOwnershipEntity(userId = challengerId, cardId = "CARD_002", quantity = 1),
                CardOwnershipEntity(userId = challengerId, cardId = "CARD_003", quantity = 1),
                CardOwnershipEntity(userId = challengerId, cardId = "CARD_004", quantity = 1),
                CardOwnershipEntity(userId = challengerId, cardId = "CARD_005", quantity = 1)
            )
        )
        whenever(cardsRepository.findByUserId(eq(friendId))).thenReturn(
            listOf(
                CardOwnershipEntity(userId = friendId, cardId = "CARD_006", quantity = 1),
                CardOwnershipEntity(userId = friendId, cardId = "CARD_007", quantity = 1),
                CardOwnershipEntity(userId = friendId, cardId = "CARD_008", quantity = 1),
                CardOwnershipEntity(userId = friendId, cardId = "CARD_009", quantity = 1),
                CardOwnershipEntity(userId = friendId, cardId = "CARD_010", quantity = 1)
            )
        )

        whenever(progressRepository.findById(eq(challengerId))).thenReturn(Optional.of(PlayerProgressEntity(userId = challengerId, rating = 1100)))
        whenever(progressRepository.findById(eq(friendId))).thenReturn(Optional.of(PlayerProgressEntity(userId = friendId, rating = 980)))
        whenever(catalogClient.fetchCardsByIds(org.mockito.kotlin.any<List<String>>())).thenAnswer {
            (it.arguments[0] as List<String>).map { id ->
                CatalogCardDto(
                    id = id,
                    name = id,
                    rarity = "COMMON",
                    topPower = 1,
                    rightPower = 1,
                    bottomPower = 1,
                    leftPower = 1,
                    artworkUrl = null
                )
            }
        }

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

        val response = service.buildInternalFriendMatchContext(challengerId, friendId)

        assertEquals(1100, response.challengerMmr)
        assertEquals(980, response.friendMmr)
        assertEquals(5, response.challengerDeckCards.size)
        assertEquals(5, response.friendDeckCards.size)
    }

    private fun testUser(userId: String): UserEntity {
        return UserEntity(
            id = userId,
            email = "$userId@example.com",
            passwordHash = "hash",
            status = UserStatus.ACTIVE,
            displayName = userId,
            avatarUrl = null,
            createdAt = Instant.now(),
            updatedAt = Instant.now(),
            lastLoginAt = null
        )
    }
}

