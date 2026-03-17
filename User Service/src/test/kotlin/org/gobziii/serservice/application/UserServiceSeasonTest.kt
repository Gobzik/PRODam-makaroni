package org.gobziii.serservice.application

import org.gobziii.serservice.application.service.AuditService
import org.gobziii.serservice.application.service.SeasonService
import org.gobziii.serservice.domain.exception.NotFoundException
import org.gobziii.serservice.domain.exception.ValidationException
import org.gobziii.serservice.domain.model.UserStatus
import org.gobziii.serservice.infrastructure.persistence.entity.PlayerSeasonStatsEntity
import org.gobziii.serservice.infrastructure.persistence.entity.SeasonEntity
import org.gobziii.serservice.infrastructure.persistence.entity.UserEntity
import org.gobziii.serservice.infrastructure.persistence.repository.PlayerSeasonStatsJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.SeasonJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.UserJpaRepository
import org.gobziii.serservice.presentation.dto.AdminUpsertSeasonRequest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.Instant

class UserServiceSeasonTest {

    // ─── helpers ────────────────────────────────────────────────────────────

    private fun createService(
        seasonRepository: SeasonJpaRepository = mock(),
        playerSeasonStatsRepository: PlayerSeasonStatsJpaRepository = mock(),
        userRepository: UserJpaRepository = mock(),
        auditService: AuditService = mock()
    ) = SeasonService(seasonRepository, playerSeasonStatsRepository, userRepository, auditService)

    private fun season(
        id: String = "season-1",
        name: String = "Сезон 1",
        isActive: Boolean = true,
        startsAt: Instant = Instant.parse("2026-03-01T00:00:00Z"),
        endsAt: Instant = Instant.parse("2026-03-31T23:59:59Z")
    ) = SeasonEntity(id = id, name = name, startsAt = startsAt, endsAt = endsAt, isActive = isActive)

    private fun stats(seasonId: String, userId: String, rating: Int, wins: Int = 0, losses: Int = 0) =
        PlayerSeasonStatsEntity(
            seasonId = seasonId,
            userId = userId,
            seasonRating = rating,
            seasonWins = wins,
            seasonLosses = losses,
            seasonMatchesPlayed = wins + losses
        )

    private fun user(id: String, name: String) = UserEntity(
        id = id,
        email = "$id@test.com",
        passwordHash = "hash",
        status = UserStatus.ACTIVE,
        displayName = name,
        avatarUrl = null,
        createdAt = Instant.now(),
        updatedAt = Instant.now(),
        lastLoginAt = null
    )

    // ─── getCurrentSeason ───────────────────────────────────────────────────

    @Test
    fun `getCurrentSeason throws NotFoundException when no active season`() {
        val seasonRepository = mock<SeasonJpaRepository>()
        whenever(seasonRepository.findByIsActiveTrue()).thenReturn(null)
        val service = createService(seasonRepository = seasonRepository)

        assertThrows<NotFoundException> { service.getCurrentSeason("user-1") }
    }

    @Test
    fun `getCurrentSeason returns top players ordered by rating`() {
        val seasonRepository = mock<SeasonJpaRepository>()
        val statsRepository = mock<PlayerSeasonStatsJpaRepository>()
        val userRepository = mock<UserJpaRepository>()

        val s = season()
        whenever(seasonRepository.findByIsActiveTrue()).thenReturn(s)
        whenever(statsRepository.findBySeasonIdOrderBySeasonRatingDesc("season-1")).thenReturn(
            listOf(
                stats("season-1", "u3", rating = 1300, wins = 5),
                stats("season-1", "u1", rating = 1200, wins = 3),
                stats("season-1", "u2", rating = 1100, wins = 2)
            )
        )
        whenever(userRepository.findByIdIn(any())).thenReturn(
            listOf(user("u1", "Alice"), user("u2", "Bob"), user("u3", "Charlie"))
        )

        val service = createService(seasonRepository, statsRepository, userRepository)
        val result = service.getCurrentSeason("u1", topSize = 10)

        assertEquals("season-1", result.seasonId)
        assertEquals("Сезон 1", result.name)
        assertEquals(3, result.topPlayers.size)
        assertEquals("Charlie", result.topPlayers[0].username)
        assertEquals(1300, result.topPlayers[0].seasonRating)
        assertEquals(1, result.topPlayers[0].position)
        assertEquals("Alice", result.topPlayers[1].username)
        assertEquals(2, result.topPlayers[1].position)
    }

    @Test
    fun `getCurrentSeason computes myPosition correctly`() {
        val seasonRepository = mock<SeasonJpaRepository>()
        val statsRepository = mock<PlayerSeasonStatsJpaRepository>()
        val userRepository = mock<UserJpaRepository>()

        whenever(seasonRepository.findByIsActiveTrue()).thenReturn(season())
        whenever(statsRepository.findBySeasonIdOrderBySeasonRatingDesc("season-1")).thenReturn(
            listOf(
                stats("season-1", "u1", 1400),
                stats("season-1", "u2", 1250),
                stats("season-1", "u3", 1100)
            )
        )
        whenever(userRepository.findByIdIn(any())).thenReturn(
            listOf(user("u1", "A"), user("u2", "B"), user("u3", "C"))
        )

        val service = createService(seasonRepository, statsRepository, userRepository)

        val forU1 = service.getCurrentSeason("u1")
        assertEquals(1, forU1.myPosition)
        assertEquals(1400, forU1.mySeasonRating)

        val forU3 = service.getCurrentSeason("u3")
        assertEquals(3, forU3.myPosition)
        assertEquals(1100, forU3.mySeasonRating)
    }

    @Test
    fun `getCurrentSeason returns null myPosition when player has no stats`() {
        val seasonRepository = mock<SeasonJpaRepository>()
        val statsRepository = mock<PlayerSeasonStatsJpaRepository>()
        val userRepository = mock<UserJpaRepository>()

        whenever(seasonRepository.findByIsActiveTrue()).thenReturn(season())
        whenever(statsRepository.findBySeasonIdOrderBySeasonRatingDesc("season-1")).thenReturn(
            listOf(stats("season-1", "u1", 1300))
        )
        whenever(userRepository.findByIdIn(any())).thenReturn(listOf(user("u1", "Alice")))

        val service = createService(seasonRepository, statsRepository, userRepository)
        val result = service.getCurrentSeason("unknown-user")

        assertNull(result.myPosition)
        assertNull(result.mySeasonRating)
    }

    @Test
    fun `getCurrentSeason respects topSize limit`() {
        val seasonRepository = mock<SeasonJpaRepository>()
        val statsRepository = mock<PlayerSeasonStatsJpaRepository>()
        val userRepository = mock<UserJpaRepository>()

        whenever(seasonRepository.findByIsActiveTrue()).thenReturn(season())
        val allStats = (1..10).map { i -> stats("season-1", "u$i", 1500 - i * 10) }
        whenever(statsRepository.findBySeasonIdOrderBySeasonRatingDesc("season-1")).thenReturn(allStats)
        whenever(userRepository.findByIdIn(any())).thenReturn(
            allStats.map { user(it.userId, it.userId) }
        )

        val service = createService(seasonRepository, statsRepository, userRepository)
        val result = service.getCurrentSeason("u1", topSize = 3)

        assertEquals(3, result.topPlayers.size)
    }

    // ─── updatePlayerSeasonStats ─────────────────────────────────────────────

    @Test
    fun `updatePlayerSeasonStats creates new stats entry when none exists`() {
        val seasonRepository = mock<SeasonJpaRepository>()
        val statsRepository = mock<PlayerSeasonStatsJpaRepository>()

        whenever(seasonRepository.findByIsActiveTrue()).thenReturn(season())
        whenever(statsRepository.findBySeasonIdAndUserId("season-1", "u1")).thenReturn(null)
        whenever(statsRepository.save(any())).thenAnswer { it.arguments[0] }

        val service = createService(seasonRepository, statsRepository)
        service.updatePlayerSeasonStats("u1", newRating = 1050, winsDelta = 1, lossesDelta = 0)

        val captor = argumentCaptor<PlayerSeasonStatsEntity>()
        verify(statsRepository).save(captor.capture())
        val saved = captor.firstValue
        assertEquals("season-1", saved.seasonId)
        assertEquals("u1", saved.userId)
        assertEquals(1050, saved.seasonRating)
        assertEquals(1, saved.seasonWins)
        assertEquals(0, saved.seasonLosses)
        assertEquals(1, saved.seasonMatchesPlayed)
    }

    @Test
    fun `updatePlayerSeasonStats updates existing entry`() {
        val seasonRepository = mock<SeasonJpaRepository>()
        val statsRepository = mock<PlayerSeasonStatsJpaRepository>()

        val existing = stats("season-1", "u1", rating = 1025, wins = 2, losses = 1)
        whenever(seasonRepository.findByIsActiveTrue()).thenReturn(season())
        whenever(statsRepository.findBySeasonIdAndUserId("season-1", "u1")).thenReturn(existing)
        whenever(statsRepository.save(any())).thenAnswer { it.arguments[0] }

        val service = createService(seasonRepository, statsRepository)
        service.updatePlayerSeasonStats("u1", newRating = 1050, winsDelta = 1, lossesDelta = 0)

        assertEquals(1050, existing.seasonRating)
        assertEquals(3, existing.seasonWins)
        assertEquals(1, existing.seasonLosses)
        assertEquals(4, existing.seasonMatchesPlayed)
    }

    @Test
    fun `updatePlayerSeasonStats does nothing when no active season`() {
        val seasonRepository = mock<SeasonJpaRepository>()
        val statsRepository = mock<PlayerSeasonStatsJpaRepository>()

        whenever(seasonRepository.findByIsActiveTrue()).thenReturn(null)

        val service = createService(seasonRepository, statsRepository)
        service.updatePlayerSeasonStats("u1", 1050, 1, 0)

        verify(statsRepository, never()).save(any())
    }

    // ─── upsertAdminSeason ───────────────────────────────────────────────────

    @Test
    fun `upsertAdminSeason creates new active season when none exists`() {
        val seasonRepository = mock<SeasonJpaRepository>()
        whenever(seasonRepository.findByIsActiveTrue()).thenReturn(null)
        whenever(seasonRepository.save(any())).thenAnswer { it.arguments[0] }

        val service = createService(seasonRepository = seasonRepository)
        val request = AdminUpsertSeasonRequest(
            name = "Сезон 1",
            startsAt = Instant.parse("2026-04-01T00:00:00Z"),
            endsAt = Instant.parse("2026-04-30T23:59:59Z")
        )

        val result = service.upsertAdminSeason(request)

        val captor = argumentCaptor<SeasonEntity>()
        verify(seasonRepository).save(captor.capture())
        val saved = captor.firstValue
        assertTrue(saved.isActive)
        assertEquals("Сезон 1", saved.name)
        assertEquals(result.name, saved.name)
        assertTrue(result.isActive)
    }

    @Test
    fun `upsertAdminSeason updates existing active season`() {
        val seasonRepository = mock<SeasonJpaRepository>()
        val existing = season(endsAt = Instant.parse("2026-03-31T23:59:59Z"))
        whenever(seasonRepository.findByIsActiveTrue()).thenReturn(existing)
        whenever(seasonRepository.save(any())).thenAnswer { it.arguments[0] }

        val service = createService(seasonRepository = seasonRepository)
        val newEnd = Instant.parse("2026-04-15T23:59:59Z")
        val request = AdminUpsertSeasonRequest(
            name = "Сезон 1 (продлён)",
            startsAt = Instant.parse("2026-03-01T00:00:00Z"),
            endsAt = newEnd
        )

        val result = service.upsertAdminSeason(request)

        assertEquals("Сезон 1 (продлён)", existing.name)
        assertEquals(newEnd, existing.endsAt)
        assertTrue(result.isActive)
    }

    @Test
    fun `upsertAdminSeason closes season if endsAt is in the past`() {
        val seasonRepository = mock<SeasonJpaRepository>()
        val existing = season()
        whenever(seasonRepository.findByIsActiveTrue()).thenReturn(existing)
        whenever(seasonRepository.save(any())).thenAnswer { it.arguments[0] }

        val service = createService(seasonRepository = seasonRepository)
        val pastEnd = Instant.now().minusSeconds(3600) // час назад
        val request = AdminUpsertSeasonRequest(
            name = "Сезон 1",
            startsAt = Instant.parse("2026-03-01T00:00:00Z"),
            endsAt = pastEnd
        )

        val result = service.upsertAdminSeason(request)

        assertFalse(result.isActive)
        assertFalse(existing.isActive)
    }

    @Test
    fun `upsertAdminSeason rejects endsAt not after startsAt`() {
        val service = createService()
        val starts = Instant.parse("2026-04-30T00:00:00Z")
        val ends = Instant.parse("2026-04-01T00:00:00Z") // раньше starts

        assertThrows<ValidationException> {
            service.upsertAdminSeason(
                AdminUpsertSeasonRequest(name = "Bad", startsAt = starts, endsAt = ends)
            )
        }
    }

    @Test
    fun `upsertAdminSeason rejects equal startsAt and endsAt`() {
        val service = createService()
        val t = Instant.parse("2026-04-01T00:00:00Z")

        assertThrows<ValidationException> {
            service.upsertAdminSeason(
                AdminUpsertSeasonRequest(name = "Bad", startsAt = t, endsAt = t)
            )
        }
    }

    @Test
    fun `getCurrentSeason returns correct rankTitle for seasonRating`() {
        val seasonRepository = mock<SeasonJpaRepository>()
        val statsRepository = mock<PlayerSeasonStatsJpaRepository>()
        val userRepository = mock<UserJpaRepository>()

        whenever(seasonRepository.findByIsActiveTrue()).thenReturn(season())
        whenever(statsRepository.findBySeasonIdOrderBySeasonRatingDesc("season-1")).thenReturn(
            listOf(
                stats("season-1", "u1", rating = 1900),  // Diamond
                stats("season-1", "u2", rating = 1600),  // Platinum
                stats("season-1", "u3", rating = 1350),  // Gold
                stats("season-1", "u4", rating = 1150),  // Silver
                stats("season-1", "u5", rating = 900)    // Bronze
            )
        )
        whenever(userRepository.findByIdIn(any())).thenReturn(
            listOf("u1", "u2", "u3", "u4", "u5").map { user(it, it) }
        )

        val service = createService(seasonRepository, statsRepository, userRepository)
        val result = service.getCurrentSeason("u1")

        assertEquals("Diamond", result.topPlayers[0].rankTitle)
        assertEquals("Platinum", result.topPlayers[1].rankTitle)
        assertEquals("Gold", result.topPlayers[2].rankTitle)
        assertEquals("Silver", result.topPlayers[3].rankTitle)
        assertEquals("Bronze", result.topPlayers[4].rankTitle)
    }

    @Test
    fun `getCurrentSeason returns empty topPlayers when no stats`() {
        val seasonRepository = mock<SeasonJpaRepository>()
        val statsRepository = mock<PlayerSeasonStatsJpaRepository>()
        val userRepository = mock<UserJpaRepository>()

        whenever(seasonRepository.findByIsActiveTrue()).thenReturn(season())
        whenever(statsRepository.findBySeasonIdOrderBySeasonRatingDesc("season-1")).thenReturn(emptyList())
        whenever(userRepository.findByIdIn(any())).thenReturn(emptyList())

        val service = createService(seasonRepository, statsRepository, userRepository)
        val result = service.getCurrentSeason("u1")

        assertNotNull(result)
        assertTrue(result.topPlayers.isEmpty())
        assertNull(result.myPosition)
    }
}

