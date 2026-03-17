package org.gobziii.matchservice.application.service

import org.gobziii.matchservice.application.port.output.MatchRepository
import org.gobziii.matchservice.application.port.output.MatchmakingQueue
import org.gobziii.matchservice.application.port.output.MessagePublisher
import org.gobziii.matchservice.domain.exception.InvalidMoveException
import org.gobziii.matchservice.domain.exception.MatchmakingException
import org.gobziii.matchservice.domain.model.BotDifficulty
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
    fun `expired turn deadline applies random auto move for current player`() {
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

        val updated = repo.findById("m4")!!
        assertEquals(MatchStatus.IN_PROGRESS, updated.status)
        assertEquals(1, updated.moves.size)
        assertEquals("p1", updated.moves.single().playerId)
        assertEquals("p2", updated.currentTurn)
        val nextDeadline = updated.turnDeadlineAt
        assertTrue(nextDeadline != null && nextDeadline.isAfter(Instant.now().minusSeconds(1)))
    }

    @Test
    fun `queued player older than 30 seconds gets bot match`() {
        val repo = FakeMatchRepository()
        val queue = FakeMatchmakingQueue()
        val botMatchService = FakeBotMatchService(repo)
        val service = MatchService(repo, queue, NoopPublisher(), botMatchService, cardStatsProvider)

        queue.queuedBefore = listOf(
            MatchmakingRequest(
                playerId = "p1",
                deckId = "d1",
                deckCards = listOf("a", "b", "c", "d", "e"),
                mmr = 1000,
                timestamp = Instant.now().minusSeconds(31)
            )
        )

        service.processLongWaitingPlayersForBot()

        assertTrue(queue.removedPlayers.contains("p1"))
        assertEquals(listOf("p1"), botMatchService.createdForPlayers)
    }

    @Test
    fun `queued player younger than 30 seconds is not moved to bot`() {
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
                timestamp = Instant.now().minusSeconds(29)
            )
        )

        service.processLongWaitingPlayersForBot()

        assertTrue(botMatchService.createdForPlayers.isEmpty())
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

    @Test
    fun `bot immediately responds after human move in pve match`() {
        val repo = FakeMatchRepository()
        val service = MatchService(repo, FakeMatchmakingQueue(), NoopPublisher(), FakeBotMatchService(), cardStatsProvider)

        repo.save(
            Match(
                id = "pve-response",
                player1Id = "p1",
                player2Id = BotMatchService.BOT_PLAYER_ID,
                player1Deck = listOf("a", "b", "c", "d", "e"),
                player2Deck = listOf("f", "g", "h", "i", "j"),
                status = MatchStatus.STARTED,
                currentTurn = "p1",
                startedAt = Instant.now()
            )
        )

        val updated = service.makeMove(
            "pve-response",
            Move(playerId = "p1", cardId = "a", position = 0)
        )

        assertEquals(2, updated.moves.size)
        assertEquals("p1", updated.currentTurn)
        assertTrue(updated.moves.any { it.playerId == BotMatchService.BOT_PLAYER_ID }, "BOT_AI должен ответить своим ходом")
    }

    @Test
    fun `queued player gets bot opening move when pve match starts with bot turn`() {
        val repo = FakeMatchRepository()
        val queue = FakeMatchmakingQueue()
        val botMatchService = FakeBotMatchService(repo, firstTurnPlayerId = BotMatchService.BOT_PLAYER_ID)
        val service = MatchService(repo, queue, NoopPublisher(), botMatchService, cardStatsProvider)

        queue.queuedBefore = listOf(
            MatchmakingRequest(
                playerId = "p1",
                deckId = "d1",
                deckCards = listOf("a", "b", "c", "d", "e"),
                mmr = 1000,
                timestamp = Instant.now().minusSeconds(31)
            )
        )

        service.processLongWaitingPlayersForBot()

        val createdMatch = repo.findById("bot-p1")!!
        assertEquals(1, createdMatch.moves.size)
        assertEquals(BotMatchService.BOT_PLAYER_ID, createdMatch.moves.single().playerId)
        assertEquals("p1", createdMatch.currentTurn)
    }

    @Test
    fun `findMatch starts bot game immediately when startWithBot is enabled`() {
        val repo = FakeMatchRepository()
        val queue = FakeMatchmakingQueue()
        val botMatchService = FakeBotMatchService(repo)
        val service = MatchService(repo, queue, NoopPublisher(), botMatchService, cardStatsProvider)

        val matchId = service.findMatch(
            MatchmakingRequest(
                playerId = "p1",
                deckId = "d1",
                deckCards = listOf("a", "b", "c", "d", "e"),
                mmr = 1000,
                gameMode = org.gobziii.matchservice.domain.model.MatchGameMode.MATCHMAKING,
                startWithBot = true
            )
        )

        assertEquals("bot-p1", matchId)
        assertEquals(listOf("p1"), botMatchService.createdForPlayers)
        assertTrue(queue.removedPlayers.isEmpty())
    }

    @Test
    fun `findMatch triggers bot opening move when immediate bot match starts with BOT_AI turn`() {
        val repo = FakeMatchRepository()
        val botMatchService = FakeBotMatchService(repo, firstTurnPlayerId = BotMatchService.BOT_PLAYER_ID)
        val service = MatchService(repo, FakeMatchmakingQueue(), NoopPublisher(), botMatchService, cardStatsProvider)

        val matchId = service.findMatch(
            MatchmakingRequest(
                playerId = "p1",
                deckId = "d1",
                deckCards = listOf("a", "b", "c", "d", "e"),
                mmr = 1000,
                gameMode = org.gobziii.matchservice.domain.model.MatchGameMode.BOT
            )
        )

        val createdMatch = repo.findById(matchId)!!
        assertEquals(1, createdMatch.moves.size)
        assertEquals(BotMatchService.BOT_PLAYER_ID, createdMatch.moves.single().playerId)
        assertEquals("p1", createdMatch.currentTurn)
    }

    @Test
    fun `findMatch normalizes requested modifiers for bot match`() {
        val repo = FakeMatchRepository()
        val botMatchService = FakeBotMatchService(repo)
        val service = MatchService(repo, FakeMatchmakingQueue(), NoopPublisher(), botMatchService, cardStatsProvider)

        val matchId = service.findMatch(
            MatchmakingRequest(
                playerId = "p1",
                deckId = "d1",
                deckCards = listOf("a", "b", "c", "d", "e"),
                mmr = 1000,
                gameMode = org.gobziii.matchservice.domain.model.MatchGameMode.BOT,
                requestedModifiers = listOf("combo", " plus ")
            )
        )

        val createdMatch = repo.findById(matchId)!!
        assertEquals(listOf("COMBO", "PLUS"), createdMatch.modifiers)
    }

    @Test
    fun `findMatch starts bot game without modifiers when they are not provided`() {
        val repo = FakeMatchRepository()
        val botMatchService = FakeBotMatchService(repo)
        val service = MatchService(repo, FakeMatchmakingQueue(), NoopPublisher(), botMatchService, cardStatsProvider)

        val matchId = service.findMatch(
            MatchmakingRequest(
                playerId = "p1",
                deckId = "d1",
                deckCards = listOf("a", "b", "c", "d", "e"),
                mmr = 1000,
                gameMode = org.gobziii.matchservice.domain.model.MatchGameMode.BOT
            )
        )

        val createdMatch = repo.findById(matchId)!!
        assertEquals(emptyList<String>(), createdMatch.modifiers)
    }

    @Test
    fun `bot difficulty is selected from mmr thresholds`() {
        assertEquals(BotDifficulty.EASY, BotMatchService.resolveDifficultyForMmr(850))
        assertEquals(BotDifficulty.MEDIUM, BotMatchService.resolveDifficultyForMmr(1000))
        assertEquals(BotDifficulty.HARD, BotMatchService.resolveDifficultyForMmr(1500))
    }

    @Test
    fun `findMatch stores selected bot difficulty in created bot match`() {
        val repo = FakeMatchRepository()
        val botMatchService = FakeBotMatchService(repo)
        val service = MatchService(repo, FakeMatchmakingQueue(), NoopPublisher(), botMatchService, cardStatsProvider)

        val matchId = service.findMatch(
            MatchmakingRequest(
                playerId = "p1",
                deckId = "d1",
                deckCards = listOf("a", "b", "c", "d", "e"),
                mmr = 1600,
                gameMode = org.gobziii.matchservice.domain.model.MatchGameMode.BOT
            )
        )

        assertEquals(BotDifficulty.HARD, repo.findById(matchId)!!.botDifficulty)
    }

    @Test
    fun `findMatch uses requested bot difficulty in BOT mode`() {
        val repo = FakeMatchRepository()
        val botMatchService = FakeBotMatchService(repo)
        val service = MatchService(repo, FakeMatchmakingQueue(), NoopPublisher(), botMatchService, cardStatsProvider)

        val matchId = service.findMatch(
            MatchmakingRequest(
                playerId = "p1",
                deckId = "d1",
                deckCards = listOf("a", "b", "c", "d", "e"),
                mmr = 1600,
                gameMode = org.gobziii.matchservice.domain.model.MatchGameMode.BOT,
                requestedBotDifficulty = BotDifficulty.EASY
            )
        )

        assertEquals(BotDifficulty.EASY, repo.findById(matchId)!!.botDifficulty)
    }

    @Test
    fun `queued player fallback to bot uses mmr difficulty even if request has explicit bot difficulty`() {
        val repo = FakeMatchRepository()
        val queue = FakeMatchmakingQueue()
        val botMatchService = FakeBotMatchService(repo)
        val service = MatchService(repo, queue, NoopPublisher(), botMatchService, cardStatsProvider)

        queue.queuedBefore = listOf(
            MatchmakingRequest(
                playerId = "p1",
                deckId = "d1",
                deckCards = listOf("a", "b", "c", "d", "e"),
                mmr = 850,
                requestedBotDifficulty = BotDifficulty.HARD,
                timestamp = Instant.now().minusSeconds(31)
            )
        )

        service.processLongWaitingPlayersForBot()

        assertEquals(BotDifficulty.EASY, repo.findById("bot-p1")!!.botDifficulty)
    }

    @Test
    fun `findMatch rejects unknown requested modifiers`() {
        val service = MatchService(
            FakeMatchRepository(),
            FakeMatchmakingQueue(),
            NoopPublisher(),
            FakeBotMatchService(),
            cardStatsProvider
        )

        assertThrows(MatchmakingException::class.java) {
            service.findMatch(
                MatchmakingRequest(
                    playerId = "p1",
                    deckId = "d1",
                    deckCards = listOf("a", "b", "c", "d", "e"),
                    mmr = 1000,
                    gameMode = org.gobziii.matchservice.domain.model.MatchGameMode.BOT,
                    requestedModifiers = listOf("not-a-modifier")
                )
            )
        }
    }

    @Test
    fun `friend invite creates match only after accept`() {
        val repo = FakeMatchRepository()
        val service = MatchService(repo, FakeMatchmakingQueue(), NoopPublisher(), FakeBotMatchService(repo), cardStatsProvider)

        val inviteId = service.createFriendInvite(
            MatchmakingRequest(
                playerId = "p1",
                deckId = "d1",
                deckCards = listOf("a", "b", "c", "d", "e"),
                mmr = 1200,
                gameMode = org.gobziii.matchservice.domain.model.MatchGameMode.FRIEND,
                targetPlayerId = "p2",
                targetDeckId = "d2",
                targetDeckCards = listOf("f", "g", "h", "i", "j"),
                targetMmr = 1100
            )
        )

        assertTrue(inviteId.isNotBlank())
        assertTrue(service.getIncomingFriendInvites("p2").any { it.id == inviteId })

        val matchId = service.acceptFriendInvite(inviteId, "p2")
        val created = repo.findById(matchId)!!

        assertEquals(org.gobziii.matchservice.domain.model.MatchGameMode.FRIEND, created.gameMode)
        assertEquals("p1", created.player1Id)
        assertEquals("p2", created.player2Id)
    }

    @Test
    fun `friend invite cannot be accepted by non-invited player`() {
        val service = MatchService(
            FakeMatchRepository(),
            FakeMatchmakingQueue(),
            NoopPublisher(),
            FakeBotMatchService(),
            cardStatsProvider
        )

        val inviteId = service.createFriendInvite(
            MatchmakingRequest(
                playerId = "p1",
                deckId = "d1",
                deckCards = listOf("a", "b", "c", "d", "e"),
                mmr = 1200,
                gameMode = org.gobziii.matchservice.domain.model.MatchGameMode.FRIEND,
                targetPlayerId = "p2",
                targetDeckId = "d2",
                targetDeckCards = listOf("f", "g", "h", "i", "j"),
                targetMmr = 1100
            )
        )

        assertThrows(MatchmakingException::class.java) {
            service.acceptFriendInvite(inviteId, "p3")
        }
    }

    @Test
    fun `friend invite reject prevents further accept`() {
        val service = MatchService(
            FakeMatchRepository(),
            FakeMatchmakingQueue(),
            NoopPublisher(),
            FakeBotMatchService(),
            cardStatsProvider
        )

        val inviteId = service.createFriendInvite(
            MatchmakingRequest(
                playerId = "p1",
                deckId = "d1",
                deckCards = listOf("a", "b", "c", "d", "e"),
                mmr = 1200,
                gameMode = org.gobziii.matchservice.domain.model.MatchGameMode.FRIEND,
                targetPlayerId = "p2",
                targetDeckId = "d2",
                targetDeckCards = listOf("f", "g", "h", "i", "j"),
                targetMmr = 1100
            )
        )

        assertTrue(service.rejectFriendInvite(inviteId, "p2"))
        assertThrows(MatchmakingException::class.java) {
            service.acceptFriendInvite(inviteId, "p2")
        }
    }

    // ─── Capture direction tests ──────────────────────────────────────────────

    /**
     * Board layout (3x3):
     *   [0][1][2]
     *   [3][4][5]
     *   [6][7][8]
     *
     * RIGHT: attacker.right vs defender.left
     * LEFT:  attacker.left  vs defender.right
     * DOWN:  attacker.bottom vs defender.top
     * UP:    attacker.top   vs defender.bottom
     */

    @Test
    fun `capture RIGHT - attacker right greater than defender left`() {
        // "a" (right=8) placed at pos 0 attacks "f" (left=3) at pos 1 → captures
        val repo = FakeMatchRepository()
        val service = MatchService(repo, FakeMatchmakingQueue(), NoopPublisher(), FakeBotMatchService(), cardStatsProvider)

        repo.save(match("cap-right",
            moves = mutableListOf(Move(playerId = "p2", cardId = "f", position = 1)),
            currentTurn = "p1"
        ))

        val result = service.makeMove("cap-right", Move(playerId = "p1", cardId = "a", position = 0))

        assertEquals("p1", result.moves.first { it.position == 1 }.playerId,
            "Card at pos 1 должна принадлежать p1 после захвата")
    }

    @Test
    fun `capture LEFT - attacker left greater than defender right`() {
        // "f" (left=3) placed at pos 1 attacks "b" (right=1) at pos 0  → left=3 > right=1 → captures
        val provider = FakeCardStatsProvider(mapOf(
            "strong-left" to MoveCardDTO("strong-left", "SL", top=1, bottom=1, left=8, right=1, rarity="COMMON"),
            "weak-right"  to MoveCardDTO("weak-right",  "WR", top=1, bottom=1, left=1, right=1, rarity="COMMON")
        ))
        val repo = FakeMatchRepository()
        val service = MatchService(repo, FakeMatchmakingQueue(), NoopPublisher(), FakeBotMatchService(), provider)

        repo.save(match("cap-left",
            p1Deck = listOf("strong-left", "x2", "x3", "x4", "x5"),
            p2Deck = listOf("weak-right",  "y2", "y3", "y4", "y5"),
            moves = mutableListOf(Move(playerId = "p2", cardId = "weak-right", position = 0)),
            currentTurn = "p1"
        ))

        val result = service.makeMove("cap-left", Move(playerId = "p1", cardId = "strong-left", position = 1))

        assertEquals("p1", result.moves.first { it.position == 0 }.playerId,
            "Card at pos 0 должна принадлежать p1 после захвата слева")
    }

    @Test
    fun `capture DOWN - attacker bottom greater than defender top`() {
        // attacker (bottom=8) at pos 0 attacks (top=1) at pos 3 → captures
        val provider = FakeCardStatsProvider(mapOf(
            "strong-bottom" to MoveCardDTO("strong-bottom", "SB", top=1, bottom=8, left=1, right=1, rarity="COMMON"),
            "weak-top"      to MoveCardDTO("weak-top",      "WT", top=1, bottom=1, left=1, right=1, rarity="COMMON")
        ))
        val repo = FakeMatchRepository()
        val service = MatchService(repo, FakeMatchmakingQueue(), NoopPublisher(), FakeBotMatchService(), provider)

        repo.save(match("cap-down",
            p1Deck = listOf("strong-bottom", "x2", "x3", "x4", "x5"),
            p2Deck = listOf("weak-top",      "y2", "y3", "y4", "y5"),
            moves = mutableListOf(Move(playerId = "p2", cardId = "weak-top", position = 3)),
            currentTurn = "p1"
        ))

        val result = service.makeMove("cap-down", Move(playerId = "p1", cardId = "strong-bottom", position = 0))

        assertEquals("p1", result.moves.first { it.position == 3 }.playerId,
            "Card at pos 3 должна принадлежать p1 после захвата снизу")
    }

    @Test
    fun `capture UP - attacker top greater than defender bottom`() {
        // attacker (top=8) at pos 3 attacks (bottom=1) at pos 0 → captures
        val provider = FakeCardStatsProvider(mapOf(
            "strong-top"    to MoveCardDTO("strong-top",    "ST", top=8, bottom=1, left=1, right=1, rarity="COMMON"),
            "weak-bottom"   to MoveCardDTO("weak-bottom",   "WB", top=1, bottom=1, left=1, right=1, rarity="COMMON")
        ))
        val repo = FakeMatchRepository()
        val service = MatchService(repo, FakeMatchmakingQueue(), NoopPublisher(), FakeBotMatchService(), provider)

        repo.save(match("cap-up",
            p1Deck = listOf("strong-top", "x2", "x3", "x4", "x5"),
            p2Deck = listOf("weak-bottom", "y2", "y3", "y4", "y5"),
            moves = mutableListOf(Move(playerId = "p2", cardId = "weak-bottom", position = 0)),
            currentTurn = "p1"
        ))

        val result = service.makeMove("cap-up", Move(playerId = "p1", cardId = "strong-top", position = 3))

        assertEquals("p1", result.moves.first { it.position == 0 }.playerId,
            "Card at pos 0 должна принадлежать p1 после захвата снизу-вверх")
    }

    // ─── No-capture edge cases ────────────────────────────────────────────────

    @Test
    fun `no capture when attacker power equals defender power`() {
        // equal power → Triple Triad не захватывает при равенстве
        val provider = FakeCardStatsProvider(mapOf(
            "equal-a" to MoveCardDTO("equal-a", "EA", top=1, bottom=1, left=1, right=5, rarity="COMMON"),
            "equal-b" to MoveCardDTO("equal-b", "EB", top=1, bottom=1, left=5, right=1, rarity="COMMON")
        ))
        val repo = FakeMatchRepository()
        val service = MatchService(repo, FakeMatchmakingQueue(), NoopPublisher(), FakeBotMatchService(), provider)

        repo.save(match("no-cap-equal",
            p1Deck = listOf("equal-a", "x2", "x3", "x4", "x5"),
            p2Deck = listOf("equal-b", "y2", "y3", "y4", "y5"),
            moves = mutableListOf(Move(playerId = "p2", cardId = "equal-b", position = 1)),
            currentTurn = "p1"
        ))

        val result = service.makeMove("no-cap-equal", Move(playerId = "p1", cardId = "equal-a", position = 0))

        assertEquals("p2", result.moves.first { it.position == 1 }.playerId,
            "При равенстве карта НЕ должна захватываться")
    }

    @Test
    fun `no capture when attacker power is lower than defender`() {
        val provider = FakeCardStatsProvider(mapOf(
            "weak-attacker"  to MoveCardDTO("weak-attacker",  "WA", top=1, bottom=1, left=1, right=2, rarity="COMMON"),
            "strong-defender" to MoveCardDTO("strong-defender","SD", top=1, bottom=1, left=9, right=1, rarity="COMMON")
        ))
        val repo = FakeMatchRepository()
        val service = MatchService(repo, FakeMatchmakingQueue(), NoopPublisher(), FakeBotMatchService(), provider)

        repo.save(match("no-cap-weaker",
            p1Deck = listOf("weak-attacker", "x2", "x3", "x4", "x5"),
            p2Deck = listOf("strong-defender", "y2", "y3", "y4", "y5"),
            moves = mutableListOf(Move(playerId = "p2", cardId = "strong-defender", position = 1)),
            currentTurn = "p1"
        ))

        val result = service.makeMove("no-cap-weaker", Move(playerId = "p1", cardId = "weak-attacker", position = 0))

        assertEquals("p2", result.moves.first { it.position == 1 }.playerId,
            "Слабый атакующий НЕ должен захватывать сильного защитника")
    }

    @Test
    fun `no capture of own card`() {
        // p1 ставит карту с right=9 рядом со своей же own-b (right=1) — захвата быть не должно
        val provider = FakeCardStatsProvider(mapOf(
            "own-a"  to MoveCardDTO("own-a",  "OA", top=1, bottom=1, left=1, right=9, rarity="COMMON"),
            "own-b"  to MoveCardDTO("own-b",  "OB", top=1, bottom=1, left=1, right=1, rarity="COMMON"),
            "p2card" to MoveCardDTO("p2card", "P2", top=1, bottom=1, left=1, right=1, rarity="COMMON")
        ))
        val repo = FakeMatchRepository()
        val service = MatchService(repo, FakeMatchmakingQueue(), NoopPublisher(), FakeBotMatchService(), provider)

        // own-b уже стоит на pos 1 — принадлежит p1
        repo.save(match("no-self-cap",
            p1Deck = listOf("own-a", "own-b", "x3", "x4", "x5"),
            p2Deck = listOf("p2card", "y2", "y3", "y4", "y5"),
            moves = mutableListOf(
                Move(playerId = "p1", cardId = "own-b", position = 1)
            ),
            currentTurn = "p1"
        ))

        // p1 ставит own-a на pos 0 — right=9 > left=1 у own-b, но own-b своя → не захватывается
        val result = service.makeMove("no-self-cap", Move(playerId = "p1", cardId = "own-a", position = 0))

        assertEquals("p1", result.moves.first { it.position == 1 }.playerId,
            "Своя карта p1 у pos 1 НЕ должна быть захвачена своей же own-a")
    }

    // ─── Chain capture ────────────────────────────────────────────────────────

    @Test
    fun `chain capture - one card captures multiple adjacent opponents simultaneously`() {
        //  Доска:        [0][p2:pos1][2]
        //                [p2:pos3][center:pos4][5]
        //                [6][7][8]
        //
        //  p1 ставит карту с top=8, left=8 на pos 4 (центр).
        //  У pos 3 (LEFT от центра)  — карта p2 с right=1  → attacker.left=8 > defender.right=1 → захват.
        //  У pos 1 (UP   от центра)  — карта p2 с bottom=1 → attacker.top=8  > defender.bottom=1 → захват.
        val provider = FakeCardStatsProvider(mapOf(
            "multi-attacker" to MoveCardDTO("multi-attacker", "MA", top=8, bottom=1, left=8, right=1, rarity="COMMON"),
            "weak-left"      to MoveCardDTO("weak-left",      "WL", top=1, bottom=1, left=1, right=1, rarity="COMMON"),
            "weak-top"       to MoveCardDTO("weak-top",       "WT", top=1, bottom=1, left=1, right=1, rarity="COMMON")
        ))
        val repo = FakeMatchRepository()
        val service = MatchService(repo, FakeMatchmakingQueue(), NoopPublisher(), FakeBotMatchService(), provider)

        repo.save(match("chain-cap",
            p1Deck = listOf("multi-attacker", "x2", "x3", "x4", "x5"),
            p2Deck = listOf("weak-left", "weak-top", "y3", "y4", "y5"),
            moves = mutableListOf(
                Move(playerId = "p2", cardId = "weak-left", position = 3),  // слева от центра
                Move(playerId = "p2", cardId = "weak-top",  position = 1)   // сверху от центра
            ),
            currentTurn = "p1"
        ))

        val result = service.makeMove("chain-cap", Move(playerId = "p1", cardId = "multi-attacker", position = 4))

        assertEquals("p1", result.moves.first { it.position == 3 }.playerId,
            "Карта p2 слева (pos 3) должна быть захвачена")
        assertEquals("p1", result.moves.first { it.position == 1 }.playerId,
            "Карта p2 сверху (pos 1) должна быть захвачена")
    }

    @Test
    fun `makeMove rejects blank moveId`() {
        val repo = FakeMatchRepository()
        val service = MatchService(repo, FakeMatchmakingQueue(), NoopPublisher(), FakeBotMatchService(), cardStatsProvider)

        repo.save(match(id = "m-blank-id", currentTurn = "p1"))

        val ex = assertThrows(InvalidMoveException::class.java) {
            service.makeMove("m-blank-id", Move(moveId = "   ", playerId = "p1", cardId = "a", position = 0))
        }

        assertTrue(ex.message!!.contains("moveId must not be blank"))
    }

    @Test
    fun `makeMove rejects occupied position`() {
        val repo = FakeMatchRepository()
        val service = MatchService(repo, FakeMatchmakingQueue(), NoopPublisher(), FakeBotMatchService(), cardStatsProvider)

        repo.save(
            match(
                id = "m-pos-taken",
                moves = mutableListOf(Move(playerId = "p2", cardId = "f", position = 0)),
                currentTurn = "p1"
            )
        )

        val ex = assertThrows(InvalidMoveException::class.java) {
            service.makeMove("m-pos-taken", Move(playerId = "p1", cardId = "a", position = 0))
        }

        assertTrue(ex.message!!.contains("already taken"))
    }

    @Test
    fun `makeMove rejects card that was already played by same player`() {
        val repo = FakeMatchRepository()
        val service = MatchService(repo, FakeMatchmakingQueue(), NoopPublisher(), FakeBotMatchService(), cardStatsProvider)

        repo.save(
            match(
                id = "m-card-reuse",
                moves = mutableListOf(Move(playerId = "p1", cardId = "a", position = 0)),
                currentTurn = "p1"
            )
        )

        val ex = assertThrows(InvalidMoveException::class.java) {
            service.makeMove("m-card-reuse", Move(playerId = "p1", cardId = "a", position = 1))
        }

        assertTrue(ex.message!!.contains("already been played"))
    }
}

private fun match(
    id: String,
    p1Deck: List<String> = listOf("a", "b", "c", "d", "e"),
    p2Deck: List<String> = listOf("f", "g", "h", "i", "j"),
    moves: MutableList<Move> = mutableListOf(),
    currentTurn: String = "p1"
) = Match(
    id = id,
    player1Id = "p1",
    player2Id = "p2",
    player1Deck = p1Deck,
    player2Deck = p2Deck,
    status = MatchStatus.IN_PROGRESS,
    currentTurn = currentTurn,
    moves = moves,
    startedAt = Instant.now()
)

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
    override fun findQueuedBefore(threshold: Instant, limit: Int): List<MatchmakingRequest> {
        return queuedBefore
            .filter { !it.timestamp.isAfter(threshold) }
            .take(limit)
    }
    override fun getQueueSize(): Int = players.size
    override fun clearQueue() = players.clear()
}

private class NoopPublisher : MessagePublisher {
    override fun publishMatchFound(matchId: String, playerId: String, opponentId: String) = Unit
    override fun publishMoveMade(matchId: String, newMove: Move, updatedMatch: Match) = Unit
    override fun publishMatchFinished(matchId: String, result: Any) = Unit
    override fun publishError(playerId: String, error: String) = Unit
}

private class FakeBotMatchService(
    private val repository: MatchRepository? = null,
    private val firstTurnPlayerId: String = "p1"
) : BotMatchService(FakeMatchRepository(), NoopPublisher(), TripleTriadBotClient("http://localhost:65535")) {
    val createdForPlayers = mutableListOf<String>()

    override fun createBotMatch(
        request: MatchmakingRequest,
        modifiers: List<String>,
        boardElements: Map<Int, String>
    ): String {
        createdForPlayers.add(request.playerId)
        val matchId = "bot-${request.playerId}"
        val difficulty = request.requestedBotDifficulty ?: resolveDifficultyForMmr(request.mmr)
        repository?.save(
            Match(
                id = matchId,
                player1Id = request.playerId,
                player2Id = BOT_PLAYER_ID,
                player1Deck = request.deckCards,
                player2Deck = listOf("f", "g", "h", "i", "j"),
                botDifficulty = difficulty,
                modifiers = modifiers,
                boardElements = boardElements,
                status = MatchStatus.STARTED,
                currentTurn = firstTurnPlayerId,
                startedAt = Instant.now(),
                turnDeadlineAt = Instant.now().plusSeconds(180)
            )
        )
        return matchId
    }

    override fun requestBotMove(match: Match, statsProvider: MatchCardStatsProvider): Move? = null
}



