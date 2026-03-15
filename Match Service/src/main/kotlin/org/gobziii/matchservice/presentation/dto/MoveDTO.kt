package org.gobziii.matchservice.presentation.dto

import org.gobziii.matchservice.domain.model.Move
import java.time.Instant

data class MoveDTO(
    val playerId: String,
    val cardId: String,
    val position: Int,
    val timestamp: Instant,
    val card: MoveCardDTO? = null
) {
    companion object {
        fun fromDomain(move: Move, card: MoveCardDTO? = null): MoveDTO {
            return MoveDTO(
                playerId = move.playerId,
                cardId = move.cardId,
                position = move.position,
                timestamp = move.timestamp,
                card = card
            )
        }

        fun toDomain(dto: MoveDTO): Move {
            return Move(
                playerId = dto.playerId,
                cardId = dto.cardId,
                position = dto.position,
                timestamp = dto.timestamp
            )
        }
    }
}

data class MakeMoveRequestDTO(
    val playerId: String,
    val cardId: String,
    val position: Int
)

data class MoveCardDTO(
    val id: String,
    val name: String,
    val top: Int,
    val bottom: Int,
    val left: Int,
    val right: Int,
    val rarity: String
)
