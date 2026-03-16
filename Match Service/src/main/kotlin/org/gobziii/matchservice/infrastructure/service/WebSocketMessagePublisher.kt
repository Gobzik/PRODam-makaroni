package org.gobziii.matchservice.infrastructure.service

import org.gobziii.matchservice.application.port.output.MessagePublisher
import org.gobziii.matchservice.domain.model.Match
import org.gobziii.matchservice.domain.model.MatchResult
import org.gobziii.matchservice.domain.model.Move
import org.springframework.messaging.simp.SimpMessagingTemplate
import org.springframework.stereotype.Service

@Service
class WebSocketMessagePublisher(
    private val messagingTemplate: SimpMessagingTemplate
): MessagePublisher {
    override fun publishMatchFound(matchId: String, playerId: String, opponentId: String) {
        val event = MatchEventDTO.MatchFound(matchId, playerId, opponentId)

        messagingTemplate.convertAndSendToUser(
            playerId,
            "/queue/match",
            event
        )

        messagingTemplate.convertAndSendToUser(
            opponentId,
            "/queue/match",
            event
        )
    }

    override fun publishMoveMade(matchId: String, newMove: Move, updatedMatch: Match) {
        val boardUpdate = BoardUpdateDTO(
            matchId = matchId,
            newMove = MoveDTO.fromDomain(newMove),
            board = updatedMatch.moves.map { MoveDTO.fromDomain(it) },
            currentTurn = updatedMatch.currentTurn
        )
        messagingTemplate.convertAndSend(
            "/topic/match/$matchId/moves",
            boardUpdate
        )
    }

    override fun publishMatchFinished(matchId: String, result: Any) {
        val resultDto = when (result) {
            is MatchResult -> MatchResultDTO.fromDomain(result)
            else -> result
        }
        messagingTemplate.convertAndSend(
            "/topic/match/$matchId/finished",
            resultDto
        )
    }

    override fun publishError(playerId: String, error: String) {
        messagingTemplate.convertAndSendToUser(
            playerId,
            "/queue/errors",
            mapOf("error" to error)
        )
    }
}

