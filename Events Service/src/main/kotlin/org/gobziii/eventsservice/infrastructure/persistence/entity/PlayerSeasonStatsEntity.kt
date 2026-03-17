package org.gobziii.eventsservice.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.PreUpdate
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "player_season_stats")
class PlayerSeasonStatsEntity(
    @Id
    val id: String = UUID.randomUUID().toString(),
    @Column(name = "season_id", nullable = false)
    val seasonId: String,
    @Column(name = "user_id", nullable = false)
    val userId: String,
    @Column(name = "username", nullable = false)
    var username: String,
    @Column(name = "avatar_url")
    var avatarUrl: String? = null,
    @Column(name = "season_rating", nullable = false)
    var seasonRating: Int = 1000,
    @Column(name = "season_wins", nullable = false)
    var seasonWins: Int = 0,
    @Column(name = "season_losses", nullable = false)
    var seasonLosses: Int = 0,
    @Column(name = "season_matches_played", nullable = false)
    var seasonMatchesPlayed: Int = 0,
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()
) {
    protected constructor() : this(seasonId = "", userId = "", username = "")

    @PreUpdate
    fun onUpdate() {
        updatedAt = Instant.now()
    }
}

