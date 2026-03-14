package org.gobziii.matchservice.infrastructure.persistence.repository

import org.gobziii.matchservice.domain.model.MatchStatus
import org.gobziii.matchservice.infrastructure.persistence.entity.MatchEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant

interface SpringDataMatchRepository : JpaRepository<MatchEntity, String> {

    fun findByPlayer1IdOrPlayer2Id(player1Id: String, player2Id: String): List<MatchEntity>

    fun findByStatus(status: MatchStatus): List<MatchEntity>

    @Query("SELECT m FROM MatchEntity m WHERE (m.player1Id = :playerId OR m.player2Id = :playerId) AND m.status IN ('STARTED', 'IN_PROGRESS')")
    fun findActiveMatchesByPlayerId(
        @Param("playerId") playerId: String,
    ): List<MatchEntity>

    @Query("SELECT m FROM MatchEntity m WHERE m.startedAt BETWEEN :start AND :end")
    fun findMatchesStartedBetween(
        @Param("start") start: Instant,
        @Param("end") end: Instant,
    ): List<MatchEntity>
}