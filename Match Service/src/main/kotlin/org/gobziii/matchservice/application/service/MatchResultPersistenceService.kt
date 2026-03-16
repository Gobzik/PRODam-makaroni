package org.gobziii.matchservice.application.service

import org.gobziii.matchservice.domain.exception.InvalidPlayerException
import org.gobziii.matchservice.domain.exception.MatchOperationException
import org.gobziii.matchservice.domain.model.Match
import org.gobziii.matchservice.domain.model.MatchResult
import org.gobziii.matchservice.domain.model.MatchStatus
import org.gobziii.matchservice.infrastructure.persistence.entity.MatchResultRewardEntity
import org.gobziii.matchservice.infrastructure.persistence.entity.PlayerRatingEntity
import org.gobziii.matchservice.infrastructure.persistence.repository.MatchResultRewardRepository
import org.gobziii.matchservice.infrastructure.persistence.repository.PlayerRatingRepository
import org.gobziii.matchservice.presentation.dto.PersistMatchResultResponseDTO
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class MatchResultPersistenceService(
    private val playerRatingRepository: PlayerRatingRepository,
    private val matchResultRewardRepository: MatchResultRewardRepository
) {

    @Transactional
    fun persistForFinishedMatchPlayers(match: Match) {
        if (match.status != MatchStatus.FINISHED || match.result == null) {
            throw MatchOperationException("Match is not finished")
        }

        sequenceOf(match.player1Id, match.player2Id)
            .filterNotNull()
            .filter { it != BotMatchService.BOT_PLAYER_ID }
            .distinct()
            .forEach { playerId -> persistResult(match, playerId) }
    }

    @Transactional
    fun persistResult(match: Match, playerId: String): PersistMatchResultResponseDTO {
        if (match.status != MatchStatus.FINISHED || match.result == null) {
            throw MatchOperationException("Match is not finished")
        }
        if (playerId != match.player1Id && playerId != match.player2Id) {
            throw InvalidPlayerException("Player is not part of this match")
        }

        val existing = matchResultRewardRepository.findByMatchIdAndPlayerId(match.id, playerId)
        if (existing != null) {
            return PersistMatchResultResponseDTO(
                newRating = existing.newRating,
                coinsEarned = existing.coinsEarned,
                ratingChange = existing.ratingChange,
                newWins = existing.newWins,
                newLosses = existing.newLosses
            )
        }

        val isWinner = when (match.result) {
            MatchResult.PLAYER1_WIN -> playerId == match.player1Id
            MatchResult.PLAYER2_WIN -> playerId == match.player2Id
            MatchResult.DRAW -> false
        }

        val ratingChange = when {
            match.result == MatchResult.DRAW -> 5
            isWinner -> 25
            else -> -15
        }
        val coinsEarned = when {
            match.result == MatchResult.DRAW -> 40
            isWinner -> 100
            else -> 20
        }

        val playerRating = playerRatingRepository.findById(playerId)
            .orElse(PlayerRatingEntity(playerId = playerId))

        playerRating.rating = (playerRating.rating + ratingChange).coerceAtLeast(0)
        if (match.result == MatchResult.DRAW) {
            // Draw keeps wins/losses unchanged.
        } else if (isWinner) {
            playerRating.wins += 1
        } else {
            playerRating.losses += 1
        }
        playerRating.coins += coinsEarned

        val savedRating = playerRatingRepository.save(playerRating)

        val reward = matchResultRewardRepository.save(
            MatchResultRewardEntity(
                matchId = match.id,
                playerId = playerId,
                ratingChange = ratingChange,
                coinsEarned = coinsEarned,
                newRating = savedRating.rating,
                newWins = savedRating.wins,
                newLosses = savedRating.losses
            )
        )

        return PersistMatchResultResponseDTO(
            newRating = reward.newRating,
            coinsEarned = reward.coinsEarned,
            ratingChange = reward.ratingChange,
            newWins = reward.newWins,
            newLosses = reward.newLosses
        )
    }
}


