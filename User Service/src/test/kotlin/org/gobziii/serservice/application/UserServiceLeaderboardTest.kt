package org.gobziii.serservice.application

import org.gobziii.serservice.application.service.AuditService
import org.gobziii.serservice.application.service.SeasonService
import org.gobziii.serservice.application.service.UserService
import org.gobziii.serservice.domain.exception.ValidationException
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
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.time.Instant

class UserServiceLeaderboardTest {

    @Test
    fun `getLeaderboard sorts by wins in desc order`() {
        val userRepository = mock<UserJpaRepository>()
        val progressRepository = mock<PlayerProgressJpaRepository>()
        val service = createService(userRepository, progressRepository)

        val p1 = progress("u1", rating = 1200, wins = 5, losses = 2)
        val p2 = progress("u2", rating = 1100, wins = 9, losses = 4)
        val p3 = progress("u3", rating = 1250, wins = 3, losses = 1)

        whenever(progressRepository.findAll()).thenReturn(listOf(p1, p2, p3))
        whenever(userRepository.findByIdIn(any<List<String>>())).thenReturn(
            listOf(
                user("u1", "Alice"),
                user("u2", "Bob"),
                user("u3", "Charlie")
            )
        )

        val response = service.getLeaderboard(
            usernameQuery = null,
            minRating = null,
            maxRating = null,
            sortByRaw = "wins",
            sortDirRaw = "desc",
            limit = 10,
            offset = 0
        )

        assertEquals(3, response.total)
        assertEquals(listOf("Bob", "Alice", "Charlie"), response.items.map { it.username })
    }

    @Test
    fun `getLeaderboard applies username and rating filters`() {
        val userRepository = mock<UserJpaRepository>()
        val progressRepository = mock<PlayerProgressJpaRepository>()
        val service = createService(userRepository, progressRepository)

        whenever(progressRepository.findAll()).thenReturn(
            listOf(
                progress("u1", rating = 1250, wins = 5, losses = 2),
                progress("u2", rating = 980, wins = 7, losses = 5),
                progress("u3", rating = 1300, wins = 2, losses = 1)
            )
        )
        whenever(userRepository.findByIdIn(any<List<String>>())).thenReturn(
            listOf(
                user("u1", "Alpha"),
                user("u2", "Beta"),
                user("u3", "Alfred")
            )
        )

        val response = service.getLeaderboard(
            usernameQuery = "al",
            minRating = 1200,
            maxRating = 1280,
            sortByRaw = "rating",
            sortDirRaw = "desc",
            limit = 10,
            offset = 0
        )

        assertEquals(1, response.total)
        assertEquals("Alpha", response.items.single().username)
        assertEquals(1250, response.items.single().rating)
    }

    @Test
    fun `getLeaderboard rejects unsupported sortBy`() {
        val userRepository = mock<UserJpaRepository>()
        val progressRepository = mock<PlayerProgressJpaRepository>()
        val service = createService(userRepository, progressRepository)

        whenever(progressRepository.findAll()).thenReturn(emptyList())

        assertThrows<ValidationException> {
            service.getLeaderboard(
                usernameQuery = null,
                minRating = null,
                maxRating = null,
                sortByRaw = "not_valid",
                sortDirRaw = "desc",
                limit = 10,
                offset = 0
            )
        }
    }

    @Test
    fun `getLeaderboard applies wins and level filters`() {
        val userRepository = mock<UserJpaRepository>()
        val progressRepository = mock<PlayerProgressJpaRepository>()
        val service = createService(userRepository, progressRepository)

        whenever(progressRepository.findAll()).thenReturn(
            listOf(
                progress("u1", rating = 1250, wins = 10, losses = 5, level = 4),
                progress("u2", rating = 1320, wins = 3, losses = 1, level = 2),
                progress("u3", rating = 1180, wins = 8, losses = 7, level = 5)
            )
        )
        whenever(userRepository.findByIdIn(any<List<String>>())).thenReturn(
            listOf(
                user("u1", "Alpha"),
                user("u2", "Beta"),
                user("u3", "Gamma")
            )
        )

        val response = service.getLeaderboard(
            usernameQuery = null,
            minRating = null,
            maxRating = null,
            minWins = 8,
            maxWins = 10,
            minLevel = 4,
            maxLevel = 5,
            sortByRaw = "rating",
            sortDirRaw = "desc",
            limit = 10,
            offset = 0
        )

        assertEquals(2, response.total)
        assertEquals(listOf("Alpha", "Gamma"), response.items.map { it.username })
    }

    @Test
    fun `getLeaderboard rejects invalid wins range`() {
        val userRepository = mock<UserJpaRepository>()
        val progressRepository = mock<PlayerProgressJpaRepository>()
        val service = createService(userRepository, progressRepository)

        whenever(progressRepository.findAll()).thenReturn(emptyList())

        assertThrows<ValidationException> {
            service.getLeaderboard(
                usernameQuery = null,
                minRating = null,
                maxRating = null,
                minWins = 10,
                maxWins = 2,
                sortByRaw = "rating",
                sortDirRaw = "desc",
                limit = 10,
                offset = 0
            )
        }
    }

    private fun createService(
        userRepository: UserJpaRepository,
        progressRepository: PlayerProgressJpaRepository
    ): UserService {
        return UserService(
            userRepository = userRepository,
            deckRepository = mock<DeckJpaRepository>(),
            cardsRepository = mock<CardOwnershipJpaRepository>(),
            progressRepository = progressRepository,
            matchProgressSyncRepository = mock<MatchProgressSyncJpaRepository>(),
            friendRepository = mock<PlayerFriendJpaRepository>(),
            friendRequestRepository = mock<FriendRequestJpaRepository>(),
            refreshTokenRepository = mock<RefreshTokenJpaRepository>(),
            catalogClient = mock<CatalogClient>(),
            matchClient = mock<MatchClient>(),
            auditService = mock<AuditService>(),
            seasonService = mock<SeasonService>()
        )
    }

    private fun user(id: String, displayName: String): UserEntity {
        return UserEntity(
            id = id,
            email = "$id@example.com",
            passwordHash = "hash",
            status = UserStatus.ACTIVE,
            displayName = displayName,
            avatarUrl = null,
            createdAt = Instant.now(),
            updatedAt = Instant.now(),
            lastLoginAt = null
        )
    }

    private fun progress(userId: String, rating: Int, wins: Int, losses: Int, level: Int = 1): PlayerProgressEntity {
        return PlayerProgressEntity(
            userId = userId,
            rating = rating,
            wins = wins,
            losses = losses,
            matchesPlayed = wins + losses,
            level = level,
            experience = 0,
            coins = 0,
            updatedAt = Instant.parse("2026-03-17T00:00:00Z")
        )
    }
}


