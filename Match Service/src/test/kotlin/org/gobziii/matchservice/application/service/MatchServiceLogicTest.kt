package org.gobziii.matchservice.application.service

import org.gobziii.matchservice.application.port.output.MatchRepository
import org.gobziii.matchservice.application.port.output.MatchmakingQueue
import org.gobziii.matchservice.application.port.output.MessagePublisher
import org.gobziii.matchservice.domain.exception.InvalidMoveException
import org.gobziii.matchservice.domain.exception.MatchmakingException
import org.gobziii.matchservice.domain.model.Match
import org.gobziii.matchservice.domain.model.MatchResult
import org.gobziii.matchservice.domain.model.MatchStatus
import org.gobziii.matchservice.domain.model.MatchmakingRequest
import org.gobziii.matchservice.domain.model.Move
import org.gobziii.matchservice.presentation.dto.MoveCardDTO
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant

class MatchServiceLogicTest {

    private val cardStatsProvider = FakeCardStatsProvider(
        mapOf(
            "a" to MoveCardDTO("a", "A", top = 1, bottom = 1, left = 1, right = 8, rarity = "COMMON"),
            "b" to MoveCardDTO("b", "B", top = 1, bottom = 1, left = 1, right = 1, rarity = "COMMON"),
            "c" to MoveCardDTO("c", "C", top = 1, bottom = 1, left = 1, right = 1, rarity = "COMMON"),
            "d" to MoveCardDTO("d", "D", top = 1, bottom = 1, left = 1, right = 1, rarity = "COMMON"),
            "e" to MoveCardDTO("e", "E", top = 1, bottom = 1, left = 1, right = 1, rarity = "COMMON"),
            "f" to MoveCardDTO("f", "F", top = 1, bottom = 1, left = 3, right = 1, rarity = "COMMON"),
            "g" to MoveCardDTO("g", "G", top = 1, bottom = 1, left = 1, right = 1, rarity = "COMMON"),
            "h" to MoveCardDTO("h", "H", top = 1, bottom = 1, left = 1, right = 1, rarity = "COMMON"),
            "i" to MoveCardDTO("i", "I", top = 1, bottom = 1, left = 1, right = 1, rarity = "COMMON"),
            "j" to MoveCardDTO("j", "J", top = 1, bottom = 1, left = 1, right = 1, rarity = "COMMON")
        )
    )

    @Test
    fun `cancelMatchmaking removes player from queue`() {
        val queue = FakeMatchmakingQueue().apply { addPlayer("p1") }
        val service = MatchService(FakeMatchRepository(), queue, NoopPublisher(), FakeBotMatchService(), cardStatsProvider)

        assertTrue(service.cancelMatchmaking("p1"))
        assertFalse(service.cancelMatchmaking("p1"))
    }

    @Test
    fun `findMatch rejects deck that is not exactly five cards`() {
        val service = MatchService(FakeMatchRepository(), FakeMatchmakingQueue(), NoopPublisher(), FakeBotMatchService(), cardStatsProvider)

        assertThrows(MatchmakingException::class.java) {
            service.findMatch(
                MatchmakingRequest(
                    playerId = "p1",
                    deckId = "d1",
                    deckCards = listOf("c1", "c2", "c3", "c4"),
                    mmr = 1000
                )
            )
        }
    }

    @Test
    fun `makeMove rejects board position outside 3x3 range`() {
        val repo = FakeMatchRepository()
        val service = MatchService(repo, FakeMatchmakingQueue(), NoopPublisher(), FakeBotMatchService(), cardStatsProvider)

        repo.save(
            Match(
                id = "m1",
                player1Id = "p1",
                player2Id = "p2",
                player1Deck = listOf("a", "b", "c", "d", "e"),
                player2Deck = listOf("f", "g", "h", "i", "j"),
                status = MatchStatus.STARTED,
                currentTurn = "p1",
                startedAt = Instant.now()
            )
        )

        assertThrows(InvalidMoveException::class.java) {
            service.makeMove(
                "m1",
                Move(playerId = "p1", cardId = "a", position = 9)
            )
        }
    }

    @Test
    fun `match finishes on ninth move and result is based on occupied cells`() {
        val repo = FakeMatchRepository()
        val service = MatchService(repo, FakeMatchmakingQueue(), NoopPublisher(), FakeBotMatchService(), cardStatsProvider)

        val moves = mutableListOf(
            Move(playerId = "p1", cardId = "a", position = 0),
            Move(playerId = "p2", cardId = "f", position = 1),
            Move(playerId = "p1", cardId = "b", position = 2),
            Move(playerId = "p2", cardId = "g", position = 3),
            Move(playerId = "p1", cardId = "c", position = 4),
            Move(playerId = "p2", cardId = "h", position = 5),
            Move(playerId = "p1", cardId = "d", position = 6),
            Move(playerId = "p2", cardId = "i", position = 7)
        )

        repo.save(
            Match(
                id = "m2",
                player1Id = "p1",
                player2Id = "p2",
                player1Deck = listOf("a", "b", "c", "d", "e"),
                player2Deck = listOf("f", "g", "h", "i", "j"),
                status = MatchStatus.IN_PROGRESS,
                currentTurn = "p1",
                moves = moves,
                startedAt = Instant.now()
            )
        )

        val finished = service.makeMove(
            "m2",
            Move(playerId = "p1", cardId = "e", position = 8)
        )

        assertEquals(MatchStatus.FINISHED, finished.status)
        assertEquals(MatchResult.PLAYER1_WIN, finished.result)
        assertEquals(9, finished.moves.size)
    }

    @Test
    fun `duplicate moveId with same payload is idempotent`() {
        val repo = FakeMatchRepository()
        val service = MatchService(repo, FakeMatchmakingQueue(), NoopPublisher(), FakeBotMatchService(), cardStatsProvider)

        repo.save(
            Match(
                id = "m3",
                player1Id = "p1",
                player2Id = "p2",
                player1Deck = listOf("a", "b", "c", "d", "e"),
                player2Deck = listOf("f", "g", "h", "i", "j"),
                status = MatchStatus.IN_PROGRESS,
                currentTurn = "p2",
                moves = mutableListOf(Move(moveId = "mv-1", playerId = "p1", cardId = "a", position = 0)),
                startedAt = Instant.now(),
                turnDeadlineAt = Instant.now().plusSeconds(180)
            )
        )

        val result = service.makeMove(
            "m3",
            Move(moveId = "mv-1", playerId = "p1", cardId = "a", position = 0)
        )

        assertEquals(1, result.moves.size)
        assertEquals("p2", result.currentTurn)
    }

    @Test
    fun `expired turn deadline finishes match by technical defeat`() {
        val repo = FakeMatchRepository()
        val service = MatchService(repo, FakeMatchmakingQueue(), NoopPublisher(), FakeBotMatchService(), cardStatsProvider)

        repo.save(
            Match(
                id = "m4",
                player1Id = "p1",
                player2Id = "p2",
                player1Deck = listOf("a", "b", "c", "d", "e"),
                player2Deck = listOf("f", "g", "h", "i", "j"),
                status = MatchStatus.IN_PROGRESS,
                currentTurn = "p1",
                startedAt = Instant.now(),
                turnDeadlineAt = Instant.now().minusSeconds(1)
            )
        )

        service.processExpiredTurns()

        val finished = repo.findById("m4")!!
        assertEquals(MatchStatus.FINISHED, finished.status)
        assertEquals(MatchResult.PLAYER2_WIN, finished.result)
        assertEquals(null, finished.turnDeadlineAt)
    }

    @Test
    fun `queued player older than 30 minutes gets bot match`() {
        val repo = FakeMatchRepository()
        val queue = FakeMatchmakingQueue()
        val botMatchService = FakeBotMatchService()
        val service = MatchService(repo, queue, NoopPublisher(), botMatchService, cardStatsProvider)

        queue.queuedBefore = listOf(
            MatchmakingRequest(
                playerId = "p1",
                deckId = "d1",
                deckCards = listOf("a", "b", "c", "d", "e"),
                mmr = 1000,
                timestamp = Instant.now().minusSeconds(31 * 60)
            )
        )

        service.processLongWaitingPlayersForBot()

        assertTrue(queue.removedPlayers.contains("p1"))
        assertEquals(listOf("p1"), botMatchService.createdForPlayers)
    }

    @Test
    fun `makeMove captures adjacent opponent card when side power is higher`() {
        val repo = FakeMatchRepository()
        val service = MatchService(repo, FakeMatchmakingQueue(), NoopPublisher(), FakeBotMatchService(), cardStatsProvider)

        repo.save(
            Match(
                id = "m5",
                player1Id = "p1",
                player2Id = "p2",
                player1Deck = listOf("a", "b", "c", "d", "e"),
                player2Deck = listOf("f", "g", "h", "i", "j"),
                status = MatchStatus.IN_PROGRESS,
                currentTurn = "p1",
                moves = mutableListOf(Move(playerId = "p2", cardId = "f", position = 1)),
                startedAt = Instant.now()
            )
        )

        val updated = service.makeMove(
            "m5",
            Move(playerId = "p1", cardId = "a", position = 0)
        )

        val captured = updated.moves.first { it.position == 1 }
        assertEquals("p1", captured.playerId)
    }
}

private class FakeCardStatsProvider(
    private val stats: Map<String, MoveCardDTO>
) : MatchCardStatsProvider {
    override fun resolveAll(cardIds: Collection<String>): Map<String, MoveCardDTO> {
        return cardIds.distinct().mapNotNull { id -> stats[id]?.let { id to it } }.toMap()
    }
}

private class FakeMatchRepository : MatchRepository {
    private val storage = linkedMapOf<String, Match>()

    override fun save(match: Match): Match {
        storage[match.id] = match
        return match
    }

    override fun findById(id: String): Match? = storage[id]

    override fun findByPlayerId(playerId: String): List<Match> {
        return storage.values.filter { it.player1Id == playerId || it.player2Id == playerId }
    }

    override fun findByStatus(status: MatchStatus): List<Match> {
        return storage.values.filter { it.status == status }
    }

    override fun findActiveMatches(playerId: String): List<Match> {
        return storage.values.filter {
            (it.player1Id == playerId || it.player2Id == playerId) &&
                (it.status == MatchStatus.STARTED || it.status == MatchStatus.IN_PROGRESS)
        }
    }

    override fun update(match: Match): Match {
        storage[match.id] = match
        return match
    }

    override fun delete(id: String) {
        storage.remove(id)
    }

    override fun findMatchesStartedBetween(start: Instant, end: Instant): List<Match> {
        return storage.values.filter { started ->
            val ts = started.startedAt ?: return@filter false
            (ts == start || ts.isAfter(start)) && (ts == end || ts.isBefore(end))
        }
    }
}

private class FakeMatchmakingQueue : MatchmakingQueue {
    private val players = mutableSetOf<String>()
    var queuedBefore: List<MatchmakingRequest> = emptyList()
    val removedPlayers = mutableListOf<String>()

    fun addPlayer(playerId: String) {
        players.add(playerId)
    }

    override fun addToQueue(request: MatchmakingRequest) {
        players.add(request.playerId)
    }
    override fun removeFromQueue(playerId: String): Boolean {
        removedPlayers.add(playerId)
        return players.remove(playerId) || queuedBefore.any { it.playerId == playerId }
    }
    override fun findOpponent(request: MatchmakingRequest): MatchmakingRequest? = null
    override fun findQueuedBefore(threshold: Instant, limit: Int): List<MatchmakingRequest> = queuedBefore
    override fun getQueueSize(): Int = players.size
    override fun clearQueue() = players.clear()
}

private class NoopPublisher : MessagePublisher {
    override fun publishMatchFound(matchId: String, playerId: String, opponentId: String) = Unit
    override fun publishMoveMade(matchId: String, move: Any) = Unit
    override fun publishMatchFinished(matchId: String, result: Any) = Unit
    override fun publishError(playerId: String, error: String) = Unit
}

private class FakeBotMatchService : BotMatchService(FakeMatchRepository(), NoopPublisher(), TripleTriadBotClient("http://localhost:65535")) {
    val createdForPlayers = mutableListOf<String>()

    override fun createBotMatch(request: MatchmakingRequest): String {
        createdForPlayers.add(request.playerId)
        return "bot-${request.playerId}"
    }
}



