package org.gobziii.matchservice.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "match_result_rewards")
class MatchResultRewardEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    @Column(name = "match_id", nullable = false)
    var matchId: String,
    @Column(name = "player_id", nullable = false)
    var playerId: String,
    @Column(name = "rating_change", nullable = false)
    var ratingChange: Int,
    @Column(name = "coins_earned", nullable = false)
    var coinsEarned: Int,
    @Column(name = "new_rating", nullable = false)
    var newRating: Int,
    @Column(name = "new_wins", nullable = false)
    var newWins: Int,
    @Column(name = "new_losses", nullable = false)
    var newLosses: Int,
    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.now()
) {
    protected constructor() : this(
        id = 0,
        matchId = "",
        playerId = "",
        ratingChange = 0,
        coinsEarned = 0,
        newRating = 1000,
        newWins = 0,
        newLosses = 0,
        createdAt = Instant.EPOCH
    )
}

