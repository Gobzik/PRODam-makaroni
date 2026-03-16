package org.gobziii.matchservice.application.service

import org.gobziii.matchservice.application.port.output.MatchRepository
import org.gobziii.matchservice.application.port.output.MessagePublisher
import org.gobziii.matchservice.domain.model.MatchGameMode
import org.gobziii.matchservice.domain.model.Match
import org.gobziii.matchservice.domain.model.MatchStatus
import org.gobziii.matchservice.domain.model.MatchmakingRequest
import org.gobziii.matchservice.domain.model.Move
import org.springframework.stereotype.Service
import java.time.Instant
import kotlin.random.Random

@Service
open class BotMatchService(
    private val matchRepository: MatchRepository,
    private val messagePublisher: MessagePublisher,
    private val tripleTriadBotClient: TripleTriadBotClient
) {
    companion object {
        const val BOT_PLAYER_ID = "BOT_AI"
        private const val TURN_TIMEOUT_SECONDS = 180L
    }

    open fun createBotMatch(
        request: MatchmakingRequest,
        modifiers: List<String> = emptyList(),
        boardElements: Map<Int, String> = emptyMap()
    ): String {
        val botDeck = tripleTriadBotClient.requestBotDeck(request.deckCards)
        val firstTurnPlayer = if (Random.nextBoolean()) request.playerId else BOT_PLAYER_ID

        val match = Match(
            player1Id = request.playerId,
            player2Id = BOT_PLAYER_ID,
            player1Deck = request.deckCards,
            player2Deck = botDeck,
            gameMode = MatchGameMode.BOT,
            modifiers = modifiers,
            boardElements = boardElements,
            status = MatchStatus.STARTED,
            currentTurn = firstTurnPlayer,
            startedAt = Instant.now(),
            turnDeadlineAt = Instant.now().plusSeconds(TURN_TIMEOUT_SECONDS)
        )

        val savedMatch = matchRepository.save(match)
        messagePublisher.publishMatchFound(savedMatch.id, request.playerId, BOT_PLAYER_ID)

        return savedMatch.id
    }

    open fun requestBotMove(match: Match, statsProvider: MatchCardStatsProvider): Move? {
        val decision = tripleTriadBotClient.requestBotMove(match, statsProvider) ?: return null
        return Move(
            playerId = BOT_PLAYER_ID,
            cardId = decision.cardId,
            position = decision.position
        )
    }
}


