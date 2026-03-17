package org.gobziii.eventsservice.presentation.controller

import org.gobziii.eventsservice.infrastructure.persistence.entity.PlayerSeasonStatsEntity
import org.gobziii.eventsservice.infrastructure.persistence.entity.SeasonEntity
import org.gobziii.eventsservice.infrastructure.persistence.repository.PlayerSeasonStatsJpaRepository
import org.gobziii.eventsservice.infrastructure.persistence.repository.SeasonJpaRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import java.time.Instant
import kotlin.test.assertEquals

@SpringBootTest
@ActiveProfiles("test")
class SeasonControllerIntegrationTest {

    @Autowired
    lateinit var seasonRepository: SeasonJpaRepository

    @Autowired
    lateinit var statsRepository: PlayerSeasonStatsJpaRepository

    @BeforeEach
    fun setUp() {
        statsRepository.deleteAll()
        seasonRepository.deleteAll()

        val season = seasonRepository.save(
            SeasonEntity(
                id = "season-1",
                name = "Season 1",
                startsAt = Instant.parse("2026-03-01T00:00:00Z"),
                endsAt = Instant.parse("2026-03-31T23:59:59Z"),
                isActive = true
            )
        )

        statsRepository.saveAll(
            listOf(
                PlayerSeasonStatsEntity(
                    id = "stats-1",
                    seasonId = season.id,
                    userId = "user-top",
                    username = "Alice",
                    seasonRating = 1450,
                    seasonWins = 12,
                    seasonLosses = 3,
                    seasonMatchesPlayed = 15
                ),
                PlayerSeasonStatsEntity(
                    id = "stats-2",
                    seasonId = season.id,
                    userId = "user-me",
                    username = "Bob",
                    seasonRating = 1200,
                    seasonWins = 8,
                    seasonLosses = 7,
                    seasonMatchesPlayed = 15
                )
            )
        )
    }

    @Test
    fun `season is created and retrieved correctly`() {
        val season = seasonRepository.findById("season-1")
        assertEquals(true, season.isPresent)
        assertEquals("Season 1", season.get().name)
        assertEquals(true, season.get().isActive)
    }

    @Test
    fun `player season stats are saved and retrieved`() {
        val stats = statsRepository.findAll()
        assertEquals(2, stats.size)
        assertEquals("Alice", stats[0].username)
        assertEquals(1450, stats[0].seasonRating)
    }

    @Test
    fun `stats can be found by season id`() {
        val stats = statsRepository.findAll()
        val seasonStats = stats.filter { it.seasonId == "season-1" }
        assertEquals(2, seasonStats.size)
    }
}



