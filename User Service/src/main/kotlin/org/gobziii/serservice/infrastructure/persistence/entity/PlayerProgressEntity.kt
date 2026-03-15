package org.gobziii.serservice.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.PrePersist
import jakarta.persistence.PreUpdate
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "player_progress")
class PlayerProgressEntity(
    @Id
    @Column(name = "user_id")
    var userId: String,
    @Column(nullable = false)
    var rating: Int = 1000,
    @Column(nullable = false)
    var level: Int = 1,
    @Column(nullable = false)
    var experience: Int = 0,
    @Column(nullable = false)
    var wins: Int = 0,
    @Column(nullable = false)
    var losses: Int = 0,
    @Column(name = "matches_played", nullable = false)
    var matchesPlayed: Int = 0,
    @Column(name = "current_streak", nullable = false)
    var currentStreak: Int = 0,
    @Column(nullable = false)
    var coins: Int = 0,
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()
) {
    protected constructor() : this(
        userId = "",
        rating = 1000,
        level = 1,
        experience = 0,
        wins = 0,
        losses = 0,
        matchesPlayed = 0,
        currentStreak = 0,
        coins = 0,
        updatedAt = Instant.EPOCH
    )

    @PrePersist
    @PreUpdate
    fun onUpdate() {
        updatedAt = Instant.now()
    }
}

