package org.gobziii.serservice.infrastructure.persistence.repository

import org.gobziii.serservice.infrastructure.persistence.entity.PlayerSeasonStatsEntity
import org.springframework.data.jpa.repository.JpaRepository

interface PlayerSeasonStatsJpaRepository : JpaRepository<PlayerSeasonStatsEntity, String> {
    fun findBySeasonIdAndUserId(seasonId: String, userId: String): PlayerSeasonStatsEntity?
    fun findBySeasonIdOrderBySeasonRatingDesc(seasonId: String): List<PlayerSeasonStatsEntity>
}

