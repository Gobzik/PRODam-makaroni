package org.gobziii.matchservice.application.service

import org.gobziii.matchservice.application.port.input.MatchUseCase
import org.gobziii.matchservice.application.port.output.MatchRepository
import org.gobziii.matchservice.application.port.output.MatchmakingQueue
import org.gobziii.matchservice.application.port.output.MessagePublisher
import org.gobziii.matchservice.domain.exception.InvalidMoveException
import org.gobziii.matchservice.domain.exception.InvalidPlayerException
import org.gobziii.matchservice.domain.exception.MatchAlreadyStartedException
import org.gobziii.matchservice.domain.exception.MatchFullException
import org.gobziii.matchservice.domain.exception.MatchNotFoundException
import org.gobziii.matchservice.domain.exception.MatchmakingException
import org.gobziii.matchservice.domain.exception.NotYourTurnException
import org.gobziii.matchservice.domain.exception.MatchOperationException
import org.gobziii.matchservice.domain.model.Match
import org.gobziii.matchservice.domain.model.MatchResult
import org.gobziii.matchservice.domain.model.MatchStatus
import org.gobziii.matchservice.domain.model.MatchmakingRequest
import org.gobziii.matchservice.domain.model.Move
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Service
@Transactional
class MatchService(
    private val matchRepository: MatchRepository,
    private val matchmakingQueue: MatchmakingQueue,
    private val messagePublisher: MessagePublisher
) : MatchUseCase {

    private val logger = LoggerFactory.getLogger(javaClass)

    override fun findMatch(request: MatchmakingRequest): String {
        logger.debug("Player {} searching for match with MMR {}", request.playerId, request.mmr)

        val activeMatches = matchRepository.findActiveMatches(request.playerId)
        if (activeMatches.isNotEmpty()) {
            throw MatchmakingException("Player already has an active match")
        }

        val opponent = matchmakingQueue.findOpponent(request)

        return if (opponent != null) {
            matchmakingQueue.removeFromQueue(opponent.playerId)
            createMatch(request, opponent)
        } else {
            matchmakingQueue.addToQueue(request)
            logger.debug("Player {} added to matchmaking queue", request.playerId)
            "QUEUED"
        }
    }

    override fun joinMatch(
        matchId: String,
        playerId: String,
        deck: List<String>
    ): Match {
        logger.debug("Player {} joining match {}", playerId, matchId)

        val match = matchRepository.findById(matchId)
            ?: throw MatchNotFoundException(matchId)

        if (match.status != MatchStatus.SEARCHING) {
            throw MatchAlreadyStartedException(matchId)
        }
        if (match.player2Id != null) {
            throw MatchFullException(matchId)
        }

        val updatedMatch = match.copy(
            player2Id = playerId,
            player2Deck = deck,
            status = MatchStatus.STARTED,
            currentTurn = match.player1Id, //First player always make first decision
            startedAt = Instant.now(),
        )

        val savedMatch = matchRepository.save(updatedMatch)

        messagePublisher.publishMatchFound(matchId, match.player1Id, playerId)

        logger.info("Match {} started between {} and {}", matchId, match.player1Id, playerId)
        return savedMatch
    }

    override fun makeMove(
        matchId: String,
        move: Move
    ): Match {
        logger.debug("Player {} making move in match {}", move.playerId, matchId)

        val match = matchRepository.findById(matchId)
            ?: throw MatchNotFoundException(matchId)

        validateMove(match, move)

        val updatedMatch = match.copy(
            moves = match.moves.toMutableList().apply { add(move) },
            currentTurn = getNextPlayer(match, move.playerId)
        )

        val savedMatch = matchRepository.update(updatedMatch)

        if (isMatchFinished(savedMatch)) {
            return finishMatch(matchId)
        }

        messagePublisher.publishMoveMade(matchId, move)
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

        val result = calculateMatchResult(match)

        val updatedMatch = match.copy(
            status = MatchStatus.FINISHED,
            result = result,
            finishedAt = Instant.now()
        )
        val savedMatch = matchRepository.update(updatedMatch)

        messagePublisher.publishMatchFinished(matchId, result)

        return savedMatch
    }

    private fun createMatch(
        request1: MatchmakingRequest,
        request2: MatchmakingRequest
    ): String {
        val match = Match(
            player1Id = request1.playerId,
            player2Id = request2.playerId,
            player1Deck = request1.deckCards,
            player2Deck = request2.deckCards,
            status = MatchStatus.STARTED,
            currentTurn = request1.playerId, //First player always make first decision
            startedAt = Instant.now(),
        )

        val savedMatch = matchRepository.save(match)

        messagePublisher.publishMatchFound(savedMatch.id, request1.playerId, request2.playerId)

        logger.info("Match created: {} between {} and {}",
            savedMatch.id, request1.playerId, request2.playerId)

        return savedMatch.id
    }

    private fun validateMove(match: Match, move: Move) {
        if (match.status != MatchStatus.STARTED && match.status != MatchStatus.IN_PROGRESS) {
            throw InvalidMoveException("Match is not in progress")
        }

        if (move.playerId != match.currentTurn) {
            throw NotYourTurnException(move.playerId)
        }

        val playerDeck = when (move.playerId) {
            match.player1Id -> match.player1Deck
            match.player2Id -> match.player2Deck ?: throw InvalidPlayerException("Player 2 has no deck")
            else -> throw InvalidPlayerException("Player not in this match")
        }

        if (!playerDeck.contains(move.cardId)) {
            throw InvalidMoveException("Player does not have this card")
        }

        validateGameRules(match, move)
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

    private fun getNextPlayer(match: Match, currentPlayerId: String): String {
        return if (currentPlayerId == match.player1Id) {
            match.player2Id ?: match.player1Id
        } else {
            match.player1Id
        }
    }

    private fun isMatchFinished(match: Match): Boolean {
        // Simple rule: match is finished when both players have played all their cards
        val p1Moves = match.moves.count { it.playerId == match.player1Id }
        val p2Moves = match.moves.count { it.playerId == match.player2Id }
        
        // Assuming deck size is the limit.
        val p1DeckSize = match.player1Deck.size
        val p2DeckSize = match.player2Deck?.size ?: 0
        
        return p1Moves >= p1DeckSize && p2Moves >= p2DeckSize
    }

    private fun calculateMatchResult(match: Match): MatchResult {
        // Random winner for now as logic is unknown
        // Or "DRAW" if moves equal?
        return MatchResult.DRAW
    }
}