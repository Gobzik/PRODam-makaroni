package org.gobziii.matchservice.infrastructure.service

import org.gobziii.matchservice.domain.model.Move
import org.gobziii.matchservice.domain.model.MatchResult

sealed class MatchEventDTO {
    data class MatchFound(
        val matchId: String,
        val playerId: String,
        val opponentId: String
    ) : MatchEventDTO()
}

data class MoveDTO(
    val moveId: String,
    val playerId: String,
    val cardId: String,
    val position: Int,
    val timestamp: String
) {
    companion object {
        fun fromDomain(move: Move): MoveDTO {
            return MoveDTO(
                moveId = move.moveId,
                playerId = move.playerId,
                cardId = move.cardId,
                position = move.position,
                timestamp = move.timestamp.toString()
            )
        }
    }
}

data class MatchResultDTO(
    val winnerId: String?,
    val result: String
) {
    companion object {
        fun fromDomain(matchResult: MatchResult): MatchResultDTO {
            return MatchResultDTO(
                winnerId = null, // Winner id is not available from enum-only result model
                result = matchResult.name
            )
        }
    }
}


