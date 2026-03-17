package org.gobziii.serservice.application

import org.gobziii.serservice.application.service.AuditService
import org.gobziii.serservice.application.service.SeasonService
import org.gobziii.serservice.application.service.UserService
import org.gobziii.serservice.domain.model.UserStatus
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
import org.gobziii.serservice.presentation.dto.InternalMatchProgressSyncRequest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.Instant
import java.util.Optional

class UserServiceMatchProgressSyncTest {

    @Test
    fun `applyMatchProgressSync updates progress once for the same match`() {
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
        val progress = PlayerProgressEntity(
            userId = userId,
            rating = 1000,
            level = 1,
            experience = 0,
            wins = 0,
            losses = 0,
            matchesPlayed = 0,
            currentStreak = 0,
            coins = 0,
            updatedAt = Instant.now()
        )

        whenever(userRepository.findById(eq(userId))).thenReturn(Optional.of(testUser(userId)))
        whenever(progressRepository.findById(eq(userId))).thenReturn(Optional.of(progress))
        whenever(matchProgressSyncRepository.existsById(eq("match-1:user-1"))).thenReturn(false, true)
        whenever(progressRepository.save(any<PlayerProgressEntity>())).thenAnswer { it.arguments[0] as PlayerProgressEntity }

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
            auditService = auditService,
            seasonService = mock<SeasonService>()
        )

        val request = InternalMatchProgressSyncRequest(
            matchId = "match-1",
            playerId = userId,
            newRating = 1025,
            coinsEarned = 100,
            winsDelta = 1,
            lossesDelta = 0
        )

        service.applyMatchProgressSync(request)
        service.applyMatchProgressSync(request)

        assertEquals(1025, progress.rating)
        assertEquals(100, progress.coins)
        assertEquals(1, progress.wins)
        assertEquals(0, progress.losses)
        assertEquals(1, progress.matchesPlayed)
        assertEquals(1, progress.currentStreak)
        assertEquals(50, progress.experience)

        verify(progressRepository, times(1)).save(any<PlayerProgressEntity>())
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

