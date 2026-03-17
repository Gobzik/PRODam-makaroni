package org.gobziii.serservice.application.service

import org.gobziii.serservice.domain.exception.NotFoundException
import org.gobziii.serservice.domain.exception.ValidationException
import org.gobziii.serservice.infrastructure.persistence.entity.PlayerSeasonStatsEntity
import org.gobziii.serservice.infrastructure.persistence.entity.SeasonEntity
import org.gobziii.serservice.infrastructure.persistence.repository.PlayerSeasonStatsJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.SeasonJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.UserJpaRepository
import org.gobziii.serservice.presentation.dto.AdminSeasonResponse
import org.gobziii.serservice.presentation.dto.AdminUpsertSeasonRequest
import org.gobziii.serservice.presentation.dto.CurrentSeasonResponse
import org.gobziii.serservice.presentation.dto.SeasonLeaderboardEntry
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Service
@Transactional
class SeasonService(
    private val seasonRepository: SeasonJpaRepository,
    private val playerSeasonStatsRepository: PlayerSeasonStatsJpaRepository,
    private val userRepository: UserJpaRepository,
    private val auditService: AuditService
) {

    companion object {
        private const val DEFAULT_TOP_SIZE = 50
        private const val MAX_TOP_SIZE = 200
    }

    /**
     * Возвращает данные активного сезона: топ игроков и позицию запрашивающего.
     * @throws NotFoundException если активного сезона нет
     */
    @Transactional(readOnly = true)
    fun getCurrentSeason(userId: String, topSize: Int = DEFAULT_TOP_SIZE): CurrentSeasonResponse {
        val effectiveTop = topSize.coerceIn(1, MAX_TOP_SIZE)
        val season = seasonRepository.findByIsActiveTrue()
            ?: throw NotFoundException("No active season found")

        val allStats = playerSeasonStatsRepository
            .findBySeasonIdOrderBySeasonRatingDesc(season.id)

        val usersById = userRepository
            .findByIdIn(allStats.map { it.userId }.distinct())
            .associateBy { it.id }

        // Позиция текущего игрока (1-based), null если ещё не играл в этом сезоне
        val myStats = allStats.indexOfFirst { it.userId == userId }
        val myPosition = if (myStats >= 0) myStats + 1 else null
        val mySeasonRating = if (myStats >= 0) allStats[myStats].seasonRating else null

        val topPlayers = allStats
            .take(effectiveTop)
            .mapIndexed { index, stats ->
                val user = usersById[stats.userId]
                SeasonLeaderboardEntry(
                    position = index + 1,
                    userId = stats.userId,
                    username = user?.displayName ?: stats.userId,
                    avatarUrl = user?.avatarUrl,
                    rankTitle = rankTitle(stats.seasonRating),
                    seasonRating = stats.seasonRating,
                    seasonWins = stats.seasonWins,
                    seasonLosses = stats.seasonLosses
                )
            }

        return CurrentSeasonResponse(
            seasonId = season.id,
            name = season.name,
            startsAt = season.startsAt,
            endsAt = season.endsAt,
            myPosition = myPosition,
            mySeasonRating = mySeasonRating,
            topPlayers = topPlayers
        )
    }

    /**
     * Обновляет (или создаёт) строку player_season_stats для текущего активного сезона.
     * Вызывается из UserService.applyMatchProgressSync.
     * Если активного сезона нет — ничего не делает (graceful degradation).
     */
    fun updatePlayerSeasonStats(
        userId: String,
        newRating: Int,
        winsDelta: Int,
        lossesDelta: Int
    ) {
        val season = seasonRepository.findByIsActiveTrue() ?: return

        val stats = playerSeasonStatsRepository
            .findBySeasonIdAndUserId(season.id, userId)
            ?: PlayerSeasonStatsEntity(seasonId = season.id, userId = userId)

        stats.seasonRating = newRating.coerceAtLeast(0)
        stats.seasonWins += winsDelta.coerceAtLeast(0)
        stats.seasonLosses += lossesDelta.coerceAtLeast(0)
        stats.seasonMatchesPlayed += 1

        playerSeasonStatsRepository.save(stats)
    }

    /**
     * Создаёт или обновляет активный сезон (Admin API).
     *
     * Логика:
     * - Если нет активного сезона → создать новый (isActive=true).
     * - Если есть активный сезон → обновить его поля (name, startsAt, endsAt).
     *   Если новый endsAt уже в прошлом → также закрыть сезон (isActive=false).
     */
    fun upsertAdminSeason(request: AdminUpsertSeasonRequest): AdminSeasonResponse {
        if (!request.endsAt.isAfter(request.startsAt)) {
            throw ValidationException("endsAt must be after startsAt")
        }

        val now = Instant.now()
        val existing = seasonRepository.findByIsActiveTrue()

        val season: SeasonEntity
        if (existing == null) {
            season = seasonRepository.save(
                SeasonEntity(
                    name = request.name,
                    startsAt = request.startsAt,
                    endsAt = request.endsAt,
                    isActive = true
                )
            )
            auditService.write(
                actorId = null,
                requestId = "admin-season-create",
                eventType = "SEASON_CREATED",
                payload = mapOf("seasonId" to season.id, "name" to season.name)
            )
        } else {
            existing.name = request.name
            existing.startsAt = request.startsAt
            existing.endsAt = request.endsAt
            // Если указанная дата окончания уже прошла — закрываем сезон
            if (request.endsAt.isBefore(now)) {
                existing.isActive = false
            }
            season = seasonRepository.save(existing)
            auditService.write(
                actorId = null,
                requestId = "admin-season-update",
                eventType = "SEASON_UPDATED",
                payload = mapOf(
                    "seasonId" to season.id,
                    "name" to season.name,
                    "isActive" to season.isActive
                )
            )
        }

        return season.toAdminResponse()
    }

    // ── private helpers ───────────────────────────────────────────────────────

    private fun rankTitle(rating: Int): String = when {
        rating >= 1800 -> "Diamond"
        rating >= 1500 -> "Platinum"
        rating >= 1300 -> "Gold"
        rating >= 1100 -> "Silver"
        else           -> "Bronze"
    }

    private fun SeasonEntity.toAdminResponse() = AdminSeasonResponse(
        seasonId = id,
        name = name,
        startsAt = startsAt,
        endsAt = endsAt,
        isActive = isActive
    )
}

