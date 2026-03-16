package org.gobziii.matchservice.infrastructure.persistence

import org.gobziii.matchservice.domain.model.Match
import org.gobziii.matchservice.domain.model.MatchStatus
import org.gobziii.matchservice.domain.model.Move
import org.gobziii.matchservice.infrastructure.persistence.adapter.MatchRepositoryAdapter
import org.gobziii.matchservice.infrastructure.persistence.entity.MatchEntity
import org.gobziii.matchservice.infrastructure.persistence.entity.MoveEntity
import org.gobziii.matchservice.infrastructure.persistence.mapper.MatchMapper
import org.gobziii.matchservice.infrastructure.persistence.repository.SpringDataMatchRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.mockito.Mockito.verify
import java.time.Instant
import java.util.Optional

class MatchPersistenceRegressionTest {

    private val mapper = MatchMapper()

    @Test
    fun `toDomain deduplicates corrupted move snapshots by board position`() {
        val entity = matchEntity("m1")
        entity.moves.addAll(
            listOf(
                moveEntity(entity, moveId = "m-1", playerId = "p1", cardId = "vkusvill", position = 2, createdAt = Instant.parse("2026-03-16T02:37:05Z")),
                moveEntity(entity, moveId = "m-1", playerId = "p2", cardId = "vkusvill", position = 2, createdAt = Instant.parse("2026-03-16T02:37:05Z")),
                moveEntity(entity, moveId = "m-2", playerId = "p2", cardId = "yandex", position = 1, createdAt = Instant.parse("2026-03-16T02:37:11Z")),
                moveEntity(entity, moveId = "m-2", playerId = "p1", cardId = "yandex", position = 1, createdAt = Instant.parse("2026-03-16T02:37:11Z")),
                moveEntity(entity, moveId = "m-3", playerId = "p1", cardId = "cheburashka", position = 4, createdAt = Instant.parse("2026-03-16T02:37:22Z"))
            )
        )

        val domain = mapper.toDomain(entity)

        assertEquals(3, domain.moves.size)
        assertEquals("p2", domain.moves.first { it.position == 2 }.playerId)
        assertEquals("p1", domain.moves.first { it.position == 1 }.playerId)
        assertEquals("p1", domain.moves.first { it.position == 4 }.playerId)
    }

    @Test
    fun `update merges into existing entity and removes duplicate move rows`() {
        val repository = mock(SpringDataMatchRepository::class.java)
        val adapter = MatchRepositoryAdapter(repository, mapper)
        val existing = matchEntity("m2")

        existing.moves.addAll(
            listOf(
                moveEntity(existing, moveId = "mv-1", playerId = "p1", cardId = "vkusvill", position = 2),
                moveEntity(existing, moveId = "mv-1", playerId = "p2", cardId = "vkusvill", position = 2),
                moveEntity(existing, moveId = "mv-2", playerId = "p1", cardId = "cheburashka", position = 4)
            )
        )

        val updatedMatch = Match(
            id = "m2",
            player1Id = "p1",
            player2Id = "p2",
            player1Deck = listOf("a", "b", "c", "d", "e"),
            player2Deck = listOf("f", "g", "h", "i", "j"),
            status = MatchStatus.IN_PROGRESS,
            currentTurn = "p2",
            moves = mutableListOf(
                Move(moveId = "mv-1", playerId = "p2", cardId = "vkusvill", position = 2),
                Move(moveId = "mv-2", playerId = "p1", cardId = "cheburashka", position = 4),
                Move(moveId = "mv-3", playerId = "p2", cardId = "2gis", position = 6)
            ),
            startedAt = Instant.parse("2026-03-16T02:36:44Z"),
            turnDeadlineAt = Instant.parse("2026-03-16T02:40:39Z"),
            createdAt = Instant.parse("2026-03-16T02:36:44Z")
        )

        `when`(repository.findById("m2")).thenReturn(Optional.of(existing))
        `when`(repository.save(existing)).thenAnswer { it.arguments[0] }

        adapter.update(updatedMatch)

        val captor = ArgumentCaptor.forClass(MatchEntity::class.java)
        verify(repository).save(captor.capture())
        val saved = captor.value

        assertEquals(3, saved.moves.size)
        assertEquals(1, saved.moves.count { it.moveId == "mv-1" })
        assertEquals(setOf(2, 4, 6), saved.moves.map { it.position }.toSet())
        assertTrue(saved.moves.all { it.match === saved })
    }

    private fun matchEntity(id: String): MatchEntity = MatchEntity(
        id = id,
        player1Id = "p1",
        player2Id = "p2",
        player1Deck = listOf("a", "b", "c", "d", "e"),
        player2Deck = listOf("f", "g", "h", "i", "j"),
        status = MatchStatus.IN_PROGRESS,
        currentTurn = "p1",
        startedAt = Instant.parse("2026-03-16T02:36:44Z"),
        turnDeadlineAt = Instant.parse("2026-03-16T02:40:39Z"),
        finishedAt = null,
        createdAt = Instant.parse("2026-03-16T02:36:44Z")
    )

    private fun moveEntity(
        match: MatchEntity,
        moveId: String,
        playerId: String,
        cardId: String,
        position: Int,
        createdAt: Instant = Instant.parse("2026-03-16T02:37:05Z")
    ) = MoveEntity(
        match = match,
        playerId = playerId,
        moveId = moveId,
        cardId = cardId,
        position = position,
        createdAt = createdAt
    )
}

