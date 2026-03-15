package org.gobziii.matchservice.infrastructure.persistence.repository

import org.gobziii.matchservice.infrastructure.persistence.entity.MatchResultRewardEntity
import org.springframework.data.jpa.repository.JpaRepository

interface MatchResultRewardRepository : JpaRepository<MatchResultRewardEntity, Long> {
    fun findByMatchIdAndPlayerId(matchId: String, playerId: String): MatchResultRewardEntity?
}

