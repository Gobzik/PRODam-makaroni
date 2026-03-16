package org.gobziii.matchservice.infrastructure.service

import org.gobziii.matchservice.domain.model.Match
import org.gobziii.matchservice.domain.model.Move
import org.gobziii.matchservice.domain.model.MatchResult

sealed class MatchEventDTO {
    data class MatchFound(
        val matchId: String,
        val playerId: String,
        val opponentId: String
    ) : MatchEventDTO()
}

/**
 * Событие, которое приходит мобилке после каждого хода.
 *
 * Содержит не только новую карту, но и **полный актуальный стол** (board),
 * чтобы мобилка видела захваты без дополнительного GET /matches/{id}.
 *
 * Поля:
 * - [matchId]     — ID матча
 * - [newMove]     — только что сделанный ход
 * - [board]       — все карты на столе с их текущим владельцем (после захватов)
 * - [currentTurn] — чья очередь следующей
 */
data class BoardUpdateDTO(
    val matchId: String,
    val newMove: MoveDTO,
    val board: List<MoveDTO>,
    val currentTurn: String?
)

data class MoveDTO(
    val moveId: String,
    val playerId: String,   // текущий владелец карты (меняется при захвате)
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
                winnerId = null,
                result = matchResult.name
            )
        }
    }
}




