package org.gobziii.matchservice.infrastructure.persistence.mapper

import org.gobziii.matchservice.domain.model.Match
import org.gobziii.matchservice.domain.model.Move
import org.gobziii.matchservice.infrastructure.persistence.entity.MatchEntity
import org.gobziii.matchservice.infrastructure.persistence.entity.MoveEntity
import org.springframework.stereotype.Component

@Component
class MatchMapper {

    fun toDomain(entity: MatchEntity): Match {
        val deduplicatedMoves = entity.moves
            .fold(linkedMapOf<Int, Move>()) { acc, moveEntity ->
                acc[moveEntity.position] = toDomain(moveEntity)
                acc
            }
            .toSortedMap()
            .values
            .toMutableList()

        return Match(
            id = entity.id,
            player1Id = entity.player1Id,
            player2Id = entity.player2Id.takeIf { it.isNotEmpty() },
            player1Deck = entity.player1Deck,
            player2Deck = entity.player2Deck.takeIf { entity.player2Id.isNotEmpty() },
            botDifficulty = entity.botDifficulty,
            gameMode = entity.gameMode,
            modifiers = entity.modifiers,
            boardElements = entity.boardElements,
            status = entity.status,
            currentTurn = entity.currentTurn,
            moves = deduplicatedMoves,
            result = entity.result,
            startedAt = entity.startedAt,
            turnDeadlineAt = entity.turnDeadlineAt,
            finishedAt = entity.finishedAt,
            createdAt = entity.createdAt
        )
    }

    fun toEntity(domain: Match): MatchEntity {
        val entity = MatchEntity(
            id = domain.id,
            player1Id = domain.player1Id,
            player2Id = domain.player2Id ?: "",
            player1Deck = domain.player1Deck,
            player2Deck = domain.player2Deck ?: emptyList(),
            botDifficulty = domain.botDifficulty,
            gameMode = domain.gameMode,
            modifiers = domain.modifiers,
            boardElements = domain.boardElements,
            status = domain.status,
            currentTurn = domain.currentTurn,
            result = domain.result,
            startedAt = domain.startedAt,
            turnDeadlineAt = domain.turnDeadlineAt,
            finishedAt = domain.finishedAt,
            createdAt = domain.createdAt
        )

        entity.moves = domain.moves.map { move ->
            MoveEntity(
                match = entity,
                playerId = move.playerId,
                moveId = move.moveId,
                cardId = move.cardId,
                position = move.position,
                createdAt = move.timestamp,
            )
        }.toMutableList()

        return entity
    }

    private fun toDomain(entity: MoveEntity): Move {
        return Move(
            moveId = entity.moveId,
            playerId = entity.playerId,
            cardId = entity.cardId,
            position = entity.position,
            timestamp = entity.createdAt
        )
    }
}