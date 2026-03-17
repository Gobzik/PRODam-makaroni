package org.gobziii.eventsservice.presentation.controller

import org.gobziii.eventsservice.application.service.SeasonService
import org.gobziii.eventsservice.infrastructure.persistence.entity.PlayerSeasonStatsEntity
import org.gobziii.eventsservice.infrastructure.persistence.entity.SeasonEntity
import org.gobziii.eventsservice.infrastructure.persistence.repository.PlayerSeasonStatsJpaRepository
import org.gobziii.eventsservice.infrastructure.persistence.repository.SeasonJpaRepository
import org.gobziii.eventsservice.presentation.dto.AdminUpsertSeasonRequest
import org.gobziii.eventsservice.presentation.dto.UpsertPlayerSeasonStatsRequest
import org.gobziii.eventsservice.presentation.exception.ValidationException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.ArgumentMatchers.anyList
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito
import java.time.Instant

class SeasonApiNegativeIntegrationTest {

    private val seasonRepository: SeasonJpaRepository = Mockito.mock(SeasonJpaRepository::class.java)
    private val statsRepository: PlayerSeasonStatsJpaRepository = Mockito.mock(PlayerSeasonStatsJpaRepository::class.java)

    private val service = SeasonService(seasonRepository, statsRepository)

    @Test
    fun `getCurrentSeason caps top size to max 200`() {
        val season = SeasonEntity(
            id = "s1",
            name = "Season 1",
            startsAt = Instant.parse("2026-03-01T00:00:00Z"),
            endsAt = Instant.parse("2026-03-31T23:59:59Z"),
            isActive = true
        )
        val stats = (1..250).map {
            PlayerSeasonStatsEntity(
                seasonId = "s1",
                userId = "u$it",
                username = "User$it",
                seasonRating = 1000 + (250 - it)
            )
        }

        Mockito.`when`(seasonRepository.findByIsActiveTrue()).thenReturn(season)
        Mockito.`when`(statsRepository.findBySeasonIdOrderBySeasonRatingDescUsernameAscUserIdAsc("s1")).thenReturn(stats)

        val response = service.getCurrentSeason("u1", 999)

        assertEquals(200, response.topPlayers.size)
    }

    @Test
    fun `rollover keeps one reset row per user by latest stats`() {
        var savedRows: List<PlayerSeasonStatsEntity> = emptyList()

        val active = SeasonEntity(
            id = "s-active",
            name = "Current",
            startsAt = Instant.parse("2026-03-01T00:00:00Z"),
            endsAt = Instant.parse("2026-03-31T23:59:59Z"),
            isActive = true
        )
        val newSeason = SeasonEntity(
            id = "s-new",
            name = "New",
            startsAt = Instant.parse("2026-04-01T00:00:00Z"),
            endsAt = Instant.parse("2026-04-30T23:59:59Z"),
            isActive = true
        )

        val old = PlayerSeasonStatsEntity(
            seasonId = "s-old",
            userId = "u1",
            username = "Alice-old",
            seasonRating = 1100,
            updatedAt = Instant.parse("2026-02-01T00:00:00Z")
        )
        val latest = PlayerSeasonStatsEntity(
            seasonId = "s-active",
            userId = "u1",
            username = "Alice",
            seasonRating = 1400,
            updatedAt = Instant.parse("2026-03-20T00:00:00Z")
        )

        Mockito.`when`(seasonRepository.findByIsActiveTrue()).thenReturn(active)
        Mockito.doAnswer { invocation ->
            val entity = invocation.arguments[0] as SeasonEntity
            if (entity.name == "New") newSeason else entity
        }.`when`(seasonRepository).save(any(SeasonEntity::class.java))

        Mockito.`when`(statsRepository.findAll()).thenReturn(listOf(old, latest))
        Mockito.doAnswer {
            @Suppress("UNCHECKED_CAST")
            val rows = it.arguments[0] as List<PlayerSeasonStatsEntity>
            savedRows = rows
            rows
        }.`when`(statsRepository).saveAll(anyList<PlayerSeasonStatsEntity>())

        service.rolloverSeason(
            AdminUpsertSeasonRequest(
                name = "New",
                startsAt = Instant.parse("2026-04-01T00:00:00Z"),
                endsAt = Instant.parse("2026-04-30T23:59:59Z")
            )
        )

        assertEquals(1, savedRows.size)
        assertEquals("u1", savedRows.first().userId)
        assertEquals("Alice", savedRows.first().username)
        assertEquals(1000, savedRows.first().seasonRating)
    }

    @Test
    fun `upsertPlayerStats rejects negative wins`() {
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
                    seasonRating = 1000,
                    seasonWins = -1,
                    seasonLosses = 0,
                    seasonMatchesPlayed = 0
                )
            )
        }
    }
}
