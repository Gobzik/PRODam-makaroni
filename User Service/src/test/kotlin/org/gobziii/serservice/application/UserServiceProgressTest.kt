package org.gobziii.serservice.application

import org.gobziii.serservice.application.service.AuditService
import org.gobziii.serservice.application.service.UserService
import org.gobziii.serservice.domain.model.UserStatus
import org.gobziii.serservice.infrastructure.persistence.entity.CardOwnershipEntity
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
import org.gobziii.serservice.infrastructure.service.CatalogClient
import org.gobziii.serservice.infrastructure.service.MatchClient
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.time.Instant
import java.util.Optional

class UserServiceProgressTest {

    @Test
    fun `getProgress returns real userId instead of numeric id`() {
        val userRepository = mock<UserJpaRepository>()
        val cardsRepository = mock<CardOwnershipJpaRepository>()
        val progressRepository = mock<PlayerProgressJpaRepository>()

        val userId = "50ebe7fa-93bc-4e3b-b008-0498375227a8"
        val updatedAt = Instant.parse("2026-03-16T15:16:33.663907Z")

        whenever(userRepository.findById(eq(userId))).thenReturn(
            Optional.of(
                UserEntity(
                    id = userId,
                    email = "makar@example.com",
                    passwordHash = "hash",
                    status = UserStatus.ACTIVE,
                    displayName = "Makar1",
                    avatarUrl = null,
                    createdAt = Instant.now(),
                    updatedAt = Instant.now(),
                    lastLoginAt = null
                )
            )
        )
        whenever(progressRepository.findById(eq(userId))).thenReturn(
            Optional.of(
                PlayerProgressEntity(
                    userId = userId,
                    rating = 1000,
                    wins = 0,
                    losses = 0,
                    coins = 0,
                    matchesPlayed = 0,
                    level = 1,
                    experience = 0,
                    updatedAt = updatedAt
                )
            )
        )
        whenever(cardsRepository.findByUserId(eq(userId))).thenReturn(
            listOf(
                CardOwnershipEntity(userId = userId, cardId = "gosuslugi", quantity = 1),
                CardOwnershipEntity(userId = userId, cardId = "yandex", quantity = 1)
            )
        )

        val service = UserService(
            userRepository = userRepository,
            deckRepository = mock<DeckJpaRepository>(),
            cardsRepository = cardsRepository,
            progressRepository = progressRepository,
            matchProgressSyncRepository = mock<MatchProgressSyncJpaRepository>(),
            friendRepository = mock<PlayerFriendJpaRepository>(),
            friendRequestRepository = mock<FriendRequestJpaRepository>(),
            refreshTokenRepository = mock<RefreshTokenJpaRepository>(),
            catalogClient = mock<CatalogClient>(),
            matchClient = mock<MatchClient>(),
            auditService = mock<AuditService>()
        )

        val response = service.getProgress(userId)

        assertEquals(userId, response.userId)
        assertEquals("Makar1", response.username)
        assertEquals(2, response.totalCards)
        assertEquals(updatedAt, response.updatedAt)
    }
}


