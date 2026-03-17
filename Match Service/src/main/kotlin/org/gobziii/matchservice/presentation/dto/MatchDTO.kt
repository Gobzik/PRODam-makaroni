package org.gobziii.matchservice.presentation.dto

import com.fasterxml.jackson.annotation.JsonSubTypes
import com.fasterxml.jackson.annotation.JsonTypeInfo
import org.gobziii.matchservice.domain.model.MatchGameMode
import org.gobziii.matchservice.domain.model.Match
import org.gobziii.matchservice.domain.model.MatchStatus
import org.gobziii.matchservice.domain.model.MatchResult
import java.time.Instant

data class MatchRequestDTO(
    val deckId: String? = null,
    val mmr: Int? = null
)

data class MatchResponseDTO(
    val id: String,
    val player1Id: String,
    val player2Id: String?,
    val gameMode: MatchGameMode,
    val modifiers: List<String>,
    val boardElements: Map<Int, String>,
    val status: MatchStatus,
    val currentTurn: String?,
    val moves: List<MoveDTO>,
    val result: MatchResult?,
    val startedAt: Instant?,
    val turnDeadlineAt: Instant?,
    val finishedAt: Instant?,
    val createdAt: Instant
) {
    companion object {
        fun fromDomain(match: Match): MatchResponseDTO {
            return MatchResponseDTO(
                id = match.id,
                player1Id = match.player1Id,
                player2Id = match.player2Id,
                gameMode = match.gameMode,
                modifiers = match.modifiers,
                boardElements = match.boardElements,
                status = match.status,
                currentTurn = match.currentTurn,
                moves = match.moves.map { MoveDTO.fromDomain(it) },
                result = match.result,
                startedAt = match.startedAt,
                turnDeadlineAt = match.turnDeadlineAt,
                finishedAt = match.finishedAt,
                createdAt = match.createdAt
            )
        }
    }
}


@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.PROPERTY,
    property = "type"
)
@JsonSubTypes(
    JsonSubTypes.Type(value = MatchEventDTO.MatchFound::class, name = "MATCH_FOUND"),
    JsonSubTypes.Type(value = MatchEventDTO.MoveMade::class, name = "MOVE_MADE"),
    JsonSubTypes.Type(value = MatchEventDTO.MatchFinished::class, name = "MATCH_FINISHED")
)
sealed class MatchEventDTO {
    data class MatchFound(val matchId: String, val opponentId: String) : MatchEventDTO()
    data class MoveMade(val matchId: String, val move: MoveDTO) : MatchEventDTO()
    data class MatchFinished(val matchId: String, val result: MatchResultDTO) : MatchEventDTO()
}

data class MatchResultDTO(
    val winnerId: String?,
    val result: MatchResult
)
