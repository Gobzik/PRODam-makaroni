package org.gobziii.eventsservice.application.service

import org.gobziii.eventsservice.infrastructure.persistence.entity.PlayerSeasonStatsEntity
import org.gobziii.eventsservice.infrastructure.persistence.entity.SeasonEntity
import org.gobziii.eventsservice.infrastructure.persistence.repository.PlayerSeasonStatsJpaRepository
import org.gobziii.eventsservice.infrastructure.persistence.repository.SeasonJpaRepository
import org.gobziii.eventsservice.presentation.dto.AdminSeasonResponse
import org.gobziii.eventsservice.presentation.dto.AdminUpsertSeasonRequest
import org.gobziii.eventsservice.presentation.dto.CurrentSeasonResponse
import org.gobziii.eventsservice.presentation.dto.SeasonLeaderboardEntry
import org.gobziii.eventsservice.presentation.dto.UpsertPlayerSeasonStatsRequest
import org.gobziii.eventsservice.presentation.exception.NotFoundException
import org.gobziii.eventsservice.presentation.exception.ValidationException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class SeasonService(
    private val seasonRepository: SeasonJpaRepository,
    private val playerSeasonStatsRepository: PlayerSeasonStatsJpaRepository
) {
    companion object {
        private const val DEFAULT_TOP_SIZE = 50
        private const val MAX_TOP_SIZE = 200
    }

    @Transactional(readOnly = true)
    fun getCurrentSeason(userId: String, topSize: Int = DEFAULT_TOP_SIZE): CurrentSeasonResponse {
        val season = seasonRepository.findByIsActiveTrue()
            ?: throw NotFoundException("No active season found")
        val effectiveTop = topSize.coerceIn(1, MAX_TOP_SIZE)

        val stats = playerSeasonStatsRepository
            .findBySeasonIdOrderBySeasonRatingDescUsernameAscUserIdAsc(season.id)

        val myIndex = stats.indexOfFirst { it.userId == userId }
        val myPosition = if (myIndex >= 0) myIndex + 1 else null
        val myRating = if (myIndex >= 0) stats[myIndex].seasonRating else null

        val top = stats.take(effectiveTop).mapIndexed { index, entry ->
            SeasonLeaderboardEntry(
                position = index + 1,
                userId = entry.userId,
                username = entry.username,
                avatarUrl = entry.avatarUrl,
                rankTitle = rankTitle(entry.seasonRating),
                seasonRating = entry.seasonRating,
                seasonWins = entry.seasonWins,
                seasonLosses = entry.seasonLosses
            )
        }

        return CurrentSeasonResponse(
            seasonId = season.id,
            name = season.name,
            startsAt = season.startsAt,
            endsAt = season.endsAt,
            myPosition = myPosition,
            mySeasonRating = myRating,
            topPlayers = top
        )
    }

    fun upsertAdminSeason(request: AdminUpsertSeasonRequest): AdminSeasonResponse {
        validateSeasonDates(request.startsAt, request.endsAt)

        val current = seasonRepository.findByIsActiveTrue()
        val target = if (current == null) {
            seasonRepository.save(
                SeasonEntity(
                    name = request.name.trim(),
                    startsAt = request.startsAt,
                    endsAt = request.endsAt,
                    isActive = true
                )
            )
        } else {
            // Изменение границ активного сезона по запросу администратора.
            current.name = request.name.trim()
            current.startsAt = request.startsAt
            current.endsAt = request.endsAt
            seasonRepository.save(current)
        }

        return target.toAdminResponse()
    }

    fun rolloverSeason(request: AdminUpsertSeasonRequest): AdminSeasonResponse {
        validateSeasonDates(request.startsAt, request.endsAt)

        seasonRepository.findByIsActiveTrue()?.let { active ->
            active.isActive = false
            seasonRepository.save(active)
        }

        val newSeason = seasonRepository.save(
            SeasonEntity(
                name = request.name.trim(),
                startsAt = request.startsAt,
                endsAt = request.endsAt,
                isActive = true
            )
        )

        // Новый сезон стартует с чистого рейтинга (1000) и нулевой статистики.
        val previousStats = playerSeasonStatsRepository.findAll()
            .groupBy { it.userId }
            .mapValues { (_, rows) -> rows.maxByOrNull { it.updatedAt } }
            .values
            .filterNotNull()

        if (previousStats.isNotEmpty()) {
            val resetRows = previousStats.map { old ->
                PlayerSeasonStatsEntity(
                    seasonId = newSeason.id,
                    userId = old.userId,
                    username = old.username,
                    avatarUrl = old.avatarUrl,
                    seasonRating = 1000,
                    seasonWins = 0,
                    seasonLosses = 0,
                    seasonMatchesPlayed = 0
                )
            }
            playerSeasonStatsRepository.saveAll(resetRows)
        }

        return newSeason.toAdminResponse()
    }

    fun upsertPlayerStats(request: UpsertPlayerSeasonStatsRequest) {
        val season = seasonRepository.findByIsActiveTrue()
            ?: throw NotFoundException("No active season found")

        if (request.seasonRating < 0 || request.seasonWins < 0 || request.seasonLosses < 0 || request.seasonMatchesPlayed < 0) {
            throw ValidationException("Season stats values must be non-negative")
        }

        val existing = playerSeasonStatsRepository.findBySeasonIdAndUserId(season.id, request.userId)
        val target = existing ?: PlayerSeasonStatsEntity(
            seasonId = season.id,
            userId = request.userId,
            username = request.username
        )

        target.username = request.username.trim()
        target.avatarUrl = request.avatarUrl?.trim()?.ifBlank { null }
        target.seasonRating = request.seasonRating
        target.seasonWins = request.seasonWins
        target.seasonLosses = request.seasonLosses
        target.seasonMatchesPlayed = request.seasonMatchesPlayed
        playerSeasonStatsRepository.save(target)
    }

    private fun validateSeasonDates(startsAt: java.time.Instant, endsAt: java.time.Instant) {
        if (!endsAt.isAfter(startsAt)) {
            throw ValidationException("endsAt must be after startsAt")
        }
    }

    private fun rankTitle(rating: Int): String = when {
        rating >= 1800 -> "Diamond"
        rating >= 1500 -> "Platinum"
        rating >= 1300 -> "Gold"
        rating >= 1100 -> "Silver"
        else -> "Bronze"
    }

    private fun SeasonEntity.toAdminResponse() = AdminSeasonResponse(
        seasonId = id,
        name = name,
        startsAt = startsAt,
        endsAt = endsAt,
        isActive = isActive
    )
}

