package org.gobziii.matchservice.infrastructure.service

import org.gobziii.matchservice.application.port.output.MessagePublisher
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

    override fun publishMoveMade(matchId: String, move: Any) {
        val moveDto = when (move) {
            is Move -> MoveDTO.fromDomain(move)
            else -> move
        }
        messagingTemplate.convertAndSend(
            "/topic/match/$matchId/moves",
            moveDto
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