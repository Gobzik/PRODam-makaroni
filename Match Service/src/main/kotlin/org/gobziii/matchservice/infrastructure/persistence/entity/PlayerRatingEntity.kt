package org.gobziii.matchservice.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.PrePersist
import jakarta.persistence.PreUpdate
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "player_ratings")
class PlayerRatingEntity(
    @Id
    @Column(name = "player_id", nullable = false)
    var playerId: String,
    @Column(nullable = false)
    var rating: Int = 1000,
    @Column(nullable = false)
    var wins: Int = 0,
    @Column(nullable = false)
    var losses: Int = 0,
    @Column(nullable = false)
    var coins: Int = 0,
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()
) {
    protected constructor() : this("", 1000, 0, 0, 0, Instant.EPOCH)

    @PrePersist
    @PreUpdate
    fun onUpdate() {
        updatedAt = Instant.now()
    }
}

