package org.gobziii.eventsservice.infrastructure.persistence.repository

import org.gobziii.eventsservice.infrastructure.persistence.entity.PlayerSeasonStatsEntity
import org.springframework.data.jpa.repository.JpaRepository

interface PlayerSeasonStatsJpaRepository : JpaRepository<PlayerSeasonStatsEntity, String> {
    fun findBySeasonIdAndUserId(seasonId: String, userId: String): PlayerSeasonStatsEntity?
    fun findBySeasonIdOrderBySeasonRatingDescUsernameAscUserIdAsc(seasonId: String): List<PlayerSeasonStatsEntity>
}

