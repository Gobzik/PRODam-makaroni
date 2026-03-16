package org.gobziii.matchservice.application.service

import org.gobziii.matchservice.application.port.input.MatchUseCase
import org.gobziii.matchservice.application.port.output.MatchRepository
import org.gobziii.matchservice.application.port.output.MatchmakingQueue
import org.gobziii.matchservice.application.port.output.MessagePublisher
import org.gobziii.matchservice.domain.exception.InvalidMoveException
import org.gobziii.matchservice.domain.exception.InvalidPlayerException
import org.gobziii.matchservice.domain.exception.MatchNotFoundException
import org.gobziii.matchservice.domain.exception.MatchmakingException
import org.gobziii.matchservice.domain.exception.NotYourTurnException
import org.gobziii.matchservice.domain.exception.MatchOperationException
import org.gobziii.matchservice.domain.model.Match
import org.gobziii.matchservice.domain.model.MatchGameMode
import org.gobziii.matchservice.domain.model.MatchResult
import org.gobziii.matchservice.domain.model.MatchStatus
import org.gobziii.matchservice.domain.model.MatchmakingRequest
import org.gobziii.matchservice.domain.model.Move
import org.gobziii.matchservice.presentation.dto.MoveCardDTO
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import kotlin.random.Random

@Service
@Transactional
class MatchService(
    private val matchRepository: MatchRepository,
    private val matchmakingQueue: MatchmakingQueue,
    private val messagePublisher: MessagePublisher,
    private val botMatchService: BotMatchService,
    private val cardStatsProvider: MatchCardStatsProvider,
    private val matchResultPersistenceService: MatchResultPersistenceService? = null,
    private val matchModifiersService: MatchModifiersService = MatchModifiersService()
) : MatchUseCase {

    companion object {
        private const val DECK_SIZE = 5
        private const val BOARD_SIZE = 9
        private const val TURN_TIMEOUT_SECONDS = 180L
        private const val BOT_WAIT_TIMEOUT_SECONDS = 30L
        private val BOT_POSITION_PRIORITY = listOf(4, 0, 2, 6, 8, 1, 3, 5, 7)
    }

    private val logger = LoggerFactory.getLogger(javaClass)

    override fun findMatch(request: MatchmakingRequest): String {
        logger.debug("Player {} searching for match with MMR {}", request.playerId, request.mmr)

        validateDeck(request.deckCards)

        val activeMatches = matchRepository.findActiveMatches(request.playerId)
        if (activeMatches.isNotEmpty()) {
            throw MatchmakingException("Player already has an active match")
        }

        if (request.gameMode == MatchGameMode.MATCHMAKING && request.startWithBot) {
            return botMatchService.createBotMatch(request, matchModifiersService.randomModifiers())
        }

        when (request.gameMode) {
            MatchGameMode.BOT -> {
                return botMatchService.createBotMatch(request, matchModifiersService.randomModifiers())
            }

            MatchGameMode.FRIEND -> {
                val friendId = request.targetPlayerId
                    ?: throw MatchmakingException("Friend player id is required for FRIEND mode")
                val friendDeck = request.targetDeckCards
                    ?: throw MatchmakingException("Friend deck is required for FRIEND mode")
                val friendMmr = request.targetMmr ?: 1000
                val friendDeckId = request.targetDeckId ?: "friend-deck"

                validateDeck(friendDeck)
                if (friendId == request.playerId) {
                    throw MatchmakingException("Cannot start FRIEND match with yourself")
                }
                if (matchRepository.findActiveMatches(friendId).isNotEmpty()) {
                    throw MatchmakingException("Friend already has an active match")
                }

                val friendRequest = MatchmakingRequest(
                    playerId = friendId,
                    deckId = friendDeckId,
                    deckCards = friendDeck,
                    mmr = friendMmr,
                    gameMode = MatchGameMode.FRIEND,
                    timestamp = request.timestamp
                )
                return createMatch(request, friendRequest, MatchGameMode.FRIEND)
            }

            MatchGameMode.MATCHMAKING -> {
                // Continue to queue-based branch below.
            }
        }

        val opponent = matchmakingQueue.findOpponent(request)

        return if (opponent != null) {
            matchmakingQueue.removeFromQueue(request.playerId)
            matchmakingQueue.removeFromQueue(opponent.playerId)
            createMatch(request, opponent, MatchGameMode.MATCHMAKING)
        } else {
            matchmakingQueue.addToQueue(request)
            logger.debug("Player {} added to matchmaking queue", request.playerId)
            "QUEUED"
        }
    }

    override fun cancelMatchmaking(playerId: String): Boolean {
        logger.debug("Cancel matchmaking requested by player {}", playerId)
        return matchmakingQueue.removeFromQueue(playerId)
    }

    override fun makeMove(
        matchId: String,
        move: Move
    ): Match {
        logger.debug("Player {} making move in match {}", move.playerId, matchId)

        val savedMatch = applyMove(matchId, move)
        return processBotTurnsIfNeeded(matchId, savedMatch)
    }

    private fun applyMove(
        matchId: String,
        move: Move
    ): Match {
        logger.debug("Applying move {} for player {} in match {}", move.moveId, move.playerId, matchId)

        val match = matchRepository.findById(matchId)
            ?: throw MatchNotFoundException(matchId)

        findMoveById(match, move.playerId, move.moveId)?.let { existingMove ->
            if (isSameMovePayload(existingMove, move)) {
                // Idempotent retry: return current state without applying the move twice.
                return match
            }
            throw InvalidMoveException("Duplicate moveId ${move.moveId} with different move payload")
        }

        validateMove(match, move)

        val nextTurn = getNextPlayer(match, move.playerId)

        val updatedMoves = applyCaptures(match, move)

        val updatedMatch = match.copy(
            moves = updatedMoves,
            currentTurn = nextTurn,
            status = MatchStatus.IN_PROGRESS,
            turnDeadlineAt = Instant.now().plusSeconds(TURN_TIMEOUT_SECONDS)
        )

        val savedMatch = matchRepository.update(updatedMatch)

        if (isMatchFinished(savedMatch)) {
            return finishMatch(matchId)
        }

        messagePublisher.publishMoveMade(matchId, move, savedMatch)
        return savedMatch
    }

    override fun getMatch(matchId: String): Match {
        return matchRepository.findById(matchId)
            ?: throw MatchNotFoundException(matchId)
    }

    override fun getPlayerActiveMatches(playerId: String): List<Match> {
        return matchRepository.findActiveMatches(playerId)
    }

    override fun cancelMatch(
        matchId: String,
        playerId: String
    ): Match {
        logger.info("Player {} cancelling match {}", playerId, matchId)

        val match = matchRepository.findById(matchId)
            ?: throw MatchNotFoundException(matchId)

        if (match.player1Id != playerId && match.player2Id != playerId) {
            throw InvalidPlayerException("Player is not part of this match")
        }
        if (match.status == MatchStatus.FINISHED) {
            throw MatchOperationException("Cannot cancel finished match")
        }

        val updatedMatch = match.copy(
            status = MatchStatus.CANCELED,
            currentTurn = null,
            turnDeadlineAt = null,
            finishedAt = Instant.now()
        )
        val savedMatch = matchRepository.update(updatedMatch)

        matchmakingQueue.removeFromQueue(playerId)

        return savedMatch
    }

    override fun finishMatch(matchId: String): Match {
        logger.info("Finishing match {}", matchId)

        val match = matchRepository.findById(matchId)
            ?: throw MatchNotFoundException(matchId)

        if (match.status == MatchStatus.FINISHED) {
            return match
        }
        if (match.status == MatchStatus.CANCELED) {
            throw MatchOperationException("Cannot finish canceled match")
        }

        val result = calculateMatchResult(match)

        val updatedMatch = match.copy(
            status = MatchStatus.FINISHED,
            result = result,
            currentTurn = null,
            turnDeadlineAt = null,
            finishedAt = Instant.now()
        )
        val savedMatch = matchRepository.update(updatedMatch)

        messagePublisher.publishMatchFinished(matchId, result)
        matchResultPersistenceService?.persistForFinishedMatchPlayers(savedMatch)

        return savedMatch
    }

    private fun createMatch(
        request1: MatchmakingRequest,
        request2: MatchmakingRequest,
        gameMode: MatchGameMode
    ): String {
        val firstTurnPlayer = selectFirstTurnPlayer(request1.playerId, request2.playerId)

        val match = Match(
            player1Id = request1.playerId,
            player2Id = request2.playerId,
            player1Deck = request1.deckCards,
            player2Deck = request2.deckCards,
            gameMode = gameMode,
            modifiers = matchModifiersService.randomModifiers(),
            status = MatchStatus.STARTED,
            currentTurn = firstTurnPlayer,
            startedAt = Instant.now(),
            turnDeadlineAt = Instant.now().plusSeconds(TURN_TIMEOUT_SECONDS),
        )

        val savedMatch = matchRepository.save(match)

        messagePublisher.publishMatchFound(savedMatch.id, request1.playerId, request2.playerId)

        logger.info("Match created: {} between {} and {}",
            savedMatch.id, request1.playerId, request2.playerId)

        return savedMatch.id
    }

    private fun validateDeck(deck: List<String>) {
        if (deck.size != DECK_SIZE) {
            throw MatchmakingException("Deck must contain exactly $DECK_SIZE cards")
        }
        if (deck.toSet().size != deck.size) {
            throw MatchmakingException("Deck must not contain duplicate cards")
        }
    }

    private fun selectFirstTurnPlayer(player1Id: String, player2Id: String): String {
        return if (Random.nextBoolean()) player1Id else player2Id
    }

    private fun validateMove(match: Match, move: Move) {
        if (match.status != MatchStatus.STARTED && match.status != MatchStatus.IN_PROGRESS) {
            throw InvalidMoveException("Match is not in progress")
        }

        if (match.player2Id == null || match.player2Deck == null) {
            throw InvalidMoveException("Match does not have both players")
        }

        if (move.moveId.isBlank()) {
            throw InvalidMoveException("moveId must not be blank")
        }

        if (move.position !in 0 until BOARD_SIZE) {
            throw InvalidMoveException("Position ${move.position} is out of board range 0..${BOARD_SIZE - 1}")
        }

        if (match.moves.size >= BOARD_SIZE) {
            throw InvalidMoveException("Board is already full")
        }

        if (move.playerId != match.currentTurn) {
            throw NotYourTurnException(move.playerId)
        }

        val playerDeck = when (move.playerId) {
            match.player1Id -> match.player1Deck
            match.player2Id -> requireNotNull(match.player2Deck) { "Player 2 has no deck" }
            else -> throw InvalidPlayerException("Player not in this match")
        }

        if (!playerDeck.contains(move.cardId)) {
            throw InvalidMoveException("Player does not have this card")
        }

        validateGameRules(match, move)

        val playerMoves = match.moves.count { it.playerId == move.playerId }
        if (playerMoves >= DECK_SIZE) {
            throw InvalidMoveException("Player has no cards left to play")
        }
    }

    private fun validateGameRules(match: Match, move: Move) {
        // Validate position is unique
        val isPositionTaken = match.moves.any { it.position == move.position }
        if (isPositionTaken) {
            throw InvalidMoveException("Position ${move.position} is already taken")
        }
        
        // Validate card hasn't been played yet (should be covered by deck check if deck decreases, but here deck is static list)
        // If deck is static list of initial cards, we need to check moves history.
        val hasCardBeenPlayed = match.moves.any { it.playerId == move.playerId && it.cardId == move.cardId }
        if (hasCardBeenPlayed) {
            throw InvalidMoveException("Card ${move.cardId} has already been played")
        }
    }

    override fun processExpiredTurns() {
        val now = Instant.now()
        val activeMatches = (matchRepository.findByStatus(MatchStatus.STARTED) +
            matchRepository.findByStatus(MatchStatus.IN_PROGRESS))
            .distinctBy { it.id }

        activeMatches
            .filter { it.turnDeadlineAt != null && !it.turnDeadlineAt.isAfter(now) }
            .forEach { handleTurnTimeout(it.id, now) }
    }

    override fun handlePlayerConnected(playerId: String) {
        logger.debug("Player {} connected", playerId)
    }

    override fun handlePlayerDisconnected(playerId: String) {
        logger.info("Player {} disconnected", playerId)

        val now = Instant.now()
        val activeMatches = matchRepository.findActiveMatches(playerId)
        activeMatches
            .filter { it.currentTurn == playerId }
            .forEach { match ->
                if (match.turnDeadlineAt == null) {
                    val updated = match.copy(turnDeadlineAt = now.plusSeconds(TURN_TIMEOUT_SECONDS))
                    matchRepository.update(updated)
                }
            }
    }

    fun processLongWaitingPlayersForBot() {
        val timeoutBoundary = Instant.now().minusSeconds(BOT_WAIT_TIMEOUT_SECONDS)
        val expiredRequests = matchmakingQueue.findQueuedBefore(timeoutBoundary)

        expiredRequests.forEach { request ->
            if (matchRepository.findActiveMatches(request.playerId).isNotEmpty()) {
                matchmakingQueue.removeFromQueue(request.playerId)
                return@forEach
            }

            val removed = matchmakingQueue.removeFromQueue(request.playerId)
            if (!removed) {
                return@forEach
            }

            val matchId = botMatchService.createBotMatch(request)
            processBotTurnsIfNeeded(matchId)
            logger.info("Player {} waited too long, created bot match {}", request.playerId, matchId)
        }
    }

    private fun handleTurnTimeout(matchId: String, now: Instant) {
        val current = matchRepository.findById(matchId) ?: return
        if (current.status != MatchStatus.STARTED && current.status != MatchStatus.IN_PROGRESS) {
            return
        }

        val deadline = current.turnDeadlineAt ?: return
        if (deadline.isAfter(now)) {
            return
        }

        val loserId = current.currentTurn ?: return
        val winnerId = getNextPlayer(current, loserId)
        val timeoutResult = when (winnerId) {
            current.player1Id -> MatchResult.PLAYER1_WIN
            current.player2Id -> MatchResult.PLAYER2_WIN
            else -> MatchResult.DRAW
        }

        val finishedMatch = current.copy(
            status = MatchStatus.FINISHED,
            result = timeoutResult,
            currentTurn = null,
            turnDeadlineAt = null,
            finishedAt = now
        )

        matchRepository.update(finishedMatch)
        messagePublisher.publishMatchFinished(matchId, timeoutResult)
        matchResultPersistenceService?.persistForFinishedMatchPlayers(finishedMatch)
        logger.info("Match {} finished by timeout, loser={}, winner={}", matchId, loserId, winnerId)
    }

    private fun findMoveById(match: Match, playerId: String, moveId: String): Move? {
        return match.moves.firstOrNull { it.playerId == playerId && it.moveId == moveId }
    }

    private fun isSameMovePayload(existingMove: Move, newMove: Move): Boolean {
        return existingMove.playerId == newMove.playerId &&
            existingMove.cardId == newMove.cardId &&
            existingMove.position == newMove.position
    }

    private fun applyCaptures(match: Match, newMove: Move): MutableList<Move> {
        val moves = match.moves.toMutableList().apply { add(newMove) }

        val cardIds = moves.map { it.cardId }
        val statsByCardId = cardStatsProvider.resolveAll(cardIds)
        val newCardStats = statsByCardId[newMove.cardId] ?: return moves

        val neighbors = listOfNotNull(
            neighbor(newMove.position, Direction.UP),
            neighbor(newMove.position, Direction.RIGHT),
            neighbor(newMove.position, Direction.DOWN),
            neighbor(newMove.position, Direction.LEFT)
        )

        for ((direction, neighborPosition) in neighbors) {
            val neighborIndex = moves.indexOfFirst { it.position == neighborPosition }
            if (neighborIndex < 0) continue

            val neighborMove = moves[neighborIndex]
            if (neighborMove.playerId == newMove.playerId) continue

            val neighborStats = statsByCardId[neighborMove.cardId] ?: continue
            if (winsByDirection(newCardStats, neighborStats, direction)) {
                moves[neighborIndex] = neighborMove.copy(playerId = newMove.playerId)
            }
        }

        return moves
    }

    private fun winsByDirection(attacker: MoveCardDTO, defender: MoveCardDTO, direction: Direction): Boolean {
        val attackerPower = when (direction) {
            Direction.UP -> attacker.top
            Direction.RIGHT -> attacker.right
            Direction.DOWN -> attacker.bottom
            Direction.LEFT -> attacker.left
        }
        val defenderPower = when (direction) {
            Direction.UP -> defender.bottom
            Direction.RIGHT -> defender.left
            Direction.DOWN -> defender.top
            Direction.LEFT -> defender.right
        }
        return attackerPower > defenderPower
    }

    private fun neighbor(position: Int, direction: Direction): Pair<Direction, Int>? {
        val row = position / 3
        val col = position % 3
        return when (direction) {
            Direction.UP -> if (row > 0) direction to (position - 3) else null
            Direction.RIGHT -> if (col < 2) direction to (position + 1) else null
            Direction.DOWN -> if (row < 2) direction to (position + 3) else null
            Direction.LEFT -> if (col > 0) direction to (position - 1) else null
        }
    }

    private enum class Direction {
        UP, RIGHT, DOWN, LEFT
    }

    private fun getNextPlayer(match: Match, currentPlayerId: String): String {
        return if (currentPlayerId == match.player1Id) {
            match.player2Id ?: match.player1Id
        } else {
            match.player1Id
        }
    }

    private fun processBotTurnsIfNeeded(matchId: String, initialMatch: Match? = null): Match {
        var currentMatch = initialMatch ?: matchRepository.findById(matchId)
            ?: throw MatchNotFoundException(matchId)

        while (shouldBotMove(currentMatch)) {
            val botMove = buildBotMove(currentMatch) ?: break
            currentMatch = applyMove(matchId, botMove)
        }

        return currentMatch
    }

    private fun shouldBotMove(match: Match): Boolean {
        return match.player2Id == BotMatchService.BOT_PLAYER_ID &&
            match.currentTurn == BotMatchService.BOT_PLAYER_ID &&
            (match.status == MatchStatus.STARTED || match.status == MatchStatus.IN_PROGRESS)
    }

    private fun buildBotMove(match: Match): Move? {
        botMatchService.requestBotMove(match, cardStatsProvider)?.let { remoteMove ->
            return remoteMove
        }

        val botDeck = match.player2Deck.orEmpty()
        if (botDeck.isEmpty()) {
            logger.warn("Bot match {} has no bot deck, skipping bot turn", match.id)
            return null
        }

        val occupiedPositions = match.moves.map { it.position }.toSet()
        val freePosition = BOT_POSITION_PRIORITY.firstOrNull { it !in occupiedPositions }
        if (freePosition == null) {
            logger.debug("Bot match {} has no free positions left", match.id)
            return null
        }

        val usedBotCards = match.moves
            .filter { it.playerId == BotMatchService.BOT_PLAYER_ID }
            .map { it.cardId }
            .toSet()

        val availableBotCards = botDeck.filterNot { it in usedBotCards }
        if (availableBotCards.isEmpty()) {
            logger.warn("Bot match {} has no available cards left for BOT_AI", match.id)
            return null
        }

        val statsByCardId = cardStatsProvider.resolveAll(availableBotCards)
        val selectedCardId = availableBotCards.maxByOrNull { cardId ->
            statsByCardId[cardId]?.let { it.top + it.right + it.bottom + it.left } ?: Int.MIN_VALUE
        } ?: availableBotCards.first()

        logger.debug("BOT_AI makes move in match {} with card {} at position {}", match.id, selectedCardId, freePosition)

        return Move(
            playerId = BotMatchService.BOT_PLAYER_ID,
            cardId = selectedCardId,
            position = freePosition
        )
    }

    private fun isMatchFinished(match: Match): Boolean {
        // Base Triple Triad board is 3x3, so match ends when all 9 cells are occupied.
        return match.moves.size >= BOARD_SIZE
    }

    private fun calculateMatchResult(match: Match): MatchResult {
        val player1Cells = match.moves.count { it.playerId == match.player1Id }
        val player2Cells = match.moves.count { it.playerId == match.player2Id }

        return when {
            player1Cells > player2Cells -> MatchResult.PLAYER1_WIN
            player2Cells > player1Cells -> MatchResult.PLAYER2_WIN
            else -> MatchResult.DRAW
        }
    }

}