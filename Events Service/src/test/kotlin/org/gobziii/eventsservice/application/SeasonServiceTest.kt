package org.gobziii.eventsservice.application

import org.gobziii.eventsservice.application.service.SeasonService
import org.gobziii.eventsservice.infrastructure.persistence.entity.PlayerSeasonStatsEntity
import org.gobziii.eventsservice.infrastructure.persistence.entity.SeasonEntity
import org.gobziii.eventsservice.infrastructure.persistence.repository.PlayerSeasonStatsJpaRepository
import org.gobziii.eventsservice.infrastructure.persistence.repository.SeasonJpaRepository
import org.gobziii.eventsservice.presentation.dto.AdminUpsertSeasonRequest
import org.gobziii.eventsservice.presentation.dto.UpsertPlayerSeasonStatsRequest
import org.gobziii.eventsservice.presentation.exception.NotFoundException
import org.gobziii.eventsservice.presentation.exception.ValidationException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyList
import org.mockito.Mockito
import java.time.Instant

class SeasonServiceTest {

    private val seasonRepository: SeasonJpaRepository = Mockito.mock(SeasonJpaRepository::class.java)
    private val statsRepository: PlayerSeasonStatsJpaRepository = Mockito.mock(PlayerSeasonStatsJpaRepository::class.java)

    private val service = SeasonService(seasonRepository, statsRepository)

    @Test
    fun `getCurrentSeason returns my position and top players`() {
        val season = SeasonEntity(
            id = "s1",
            name = "Season 1",
            startsAt = Instant.parse("2026-03-01T00:00:00Z"),
            endsAt = Instant.parse("2026-03-31T23:59:59Z"),
            isActive = true
        )
        Mockito.`when`(seasonRepository.findByIsActiveTrue()).thenReturn(season)
        Mockito.`when`(statsRepository.findBySeasonIdOrderBySeasonRatingDescUsernameAscUserIdAsc("s1")).thenReturn(
            listOf(
                PlayerSeasonStatsEntity(seasonId = "s1", userId = "u1", username = "Alice", seasonRating = 1300),
                PlayerSeasonStatsEntity(seasonId = "s1", userId = "u2", username = "Bob", seasonRating = 1200),
                PlayerSeasonStatsEntity(seasonId = "s1", userId = "u3", username = "Cory", seasonRating = 1100)
            )
        )

        val response = service.getCurrentSeason("u2", 2)

        assertEquals("s1", response.seasonId)
        assertEquals(2, response.myPosition)
        assertEquals(1200, response.mySeasonRating)
        assertEquals(2, response.topPlayers.size)
        assertEquals("Alice", response.topPlayers.first().username)
    }

    @Test
    fun `getCurrentSeason returns null position when user is absent`() {
        val season = SeasonEntity(
            id = "s1",
            name = "Season 1",
            startsAt = Instant.parse("2026-03-01T00:00:00Z"),
            endsAt = Instant.parse("2026-03-31T23:59:59Z"),
            isActive = true
        )
        Mockito.`when`(seasonRepository.findByIsActiveTrue()).thenReturn(season)
        Mockito.`when`(statsRepository.findBySeasonIdOrderBySeasonRatingDescUsernameAscUserIdAsc("s1")).thenReturn(emptyList())

        val response = service.getCurrentSeason("ghost", 50)

        assertNull(response.myPosition)
        assertNull(response.mySeasonRating)
        assertTrue(response.topPlayers.isEmpty())
    }

    @Test
    fun `getCurrentSeason throws if season is missing`() {
        Mockito.`when`(seasonRepository.findByIsActiveTrue()).thenReturn(null)

        assertThrows<NotFoundException> {
            service.getCurrentSeason("u1", 50)
        }
    }

    @Test
    fun `upsertAdminSeason updates existing season`() {
        val existing = SeasonEntity(
            id = "s1",
            name = "Old",
            startsAt = Instant.parse("2026-03-01T00:00:00Z"),
            endsAt = Instant.parse("2026-03-31T23:59:59Z"),
            isActive = true
        )
        Mockito.`when`(seasonRepository.findByIsActiveTrue()).thenReturn(existing)
        Mockito.doAnswer { it.arguments[0] }
            .`when`(seasonRepository)
            .save(any(SeasonEntity::class.java))

        val response = service.upsertAdminSeason(
            AdminUpsertSeasonRequest(
                name = "Season 2",
                startsAt = Instant.parse("2026-04-01T00:00:00Z"),
                endsAt = Instant.parse("2026-04-30T23:59:59Z")
            )
        )

        assertEquals("Season 2", response.name)
        assertEquals(Instant.parse("2026-04-30T23:59:59Z"), response.endsAt)
    }

    @Test
    fun `rollover resets rating`() {
        val active = SeasonEntity(
            id = "s1",
            name = "Old",
            startsAt = Instant.parse("2026-03-01T00:00:00Z"),
            endsAt = Instant.parse("2026-03-31T23:59:59Z"),
            isActive = true
        )
        Mockito.`when`(seasonRepository.findByIsActiveTrue()).thenReturn(active)
        Mockito.doAnswer { it.arguments[0] }
            .`when`(seasonRepository)
            .save(any(SeasonEntity::class.java))
        Mockito.`when`(statsRepository.findAll()).thenReturn(
            listOf(
                PlayerSeasonStatsEntity(seasonId = "s1", userId = "u1", username = "A", seasonRating = 1500),
                PlayerSeasonStatsEntity(seasonId = "s1", userId = "u2", username = "B", seasonRating = 900)
            )
        )
        Mockito.doAnswer { it.arguments[0] }
            .`when`(statsRepository)
            .saveAll(anyList<PlayerSeasonStatsEntity>())

        val response = service.rolloverSeason(
            AdminUpsertSeasonRequest(
                name = "New",
                startsAt = Instant.parse("2026-04-01T00:00:00Z"),
                endsAt = Instant.parse("2026-04-30T23:59:59Z")
            )
        )

        assertEquals("New", response.name)
        Mockito.verify(statsRepository).saveAll(anyList<PlayerSeasonStatsEntity>())
    }

    @Test
    fun `upsertPlayerStats validates non-negative values`() {
        val season = SeasonEntity(
            id = "s1",
            name = "Season 1",
            startsAt = Instant.parse("2026-03-01T00:00:00Z"),
            endsAt = Instant.parse("2026-03-31T23:59:59Z"),
            isActive = true
        )
        Mockito.`when`(seasonRepository.findByIsActiveTrue()).thenReturn(season)

        assertThrows<ValidationException> {
            service.upsertPlayerStats(
                UpsertPlayerSeasonStatsRequest(
                    userId = "u1",
                    username = "Alice",
                    seasonRating = -1,
                    seasonWins = 0,
                    seasonLosses = 0,
                    seasonMatchesPlayed = 0
                )
            )
        }
    }
}


