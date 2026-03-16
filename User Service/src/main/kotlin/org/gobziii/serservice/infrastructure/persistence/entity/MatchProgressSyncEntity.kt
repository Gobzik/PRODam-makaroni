package org.gobziii.serservice.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.PrePersist
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "match_progress_sync")
class MatchProgressSyncEntity(
    @Id
    @Column(nullable = false, updatable = false)
    var id: String,
    @Column(name = "match_id", nullable = false, updatable = false)
    var matchId: String,
    @Column(name = "player_id", nullable = false, updatable = false)
    var playerId: String,
    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.now()
) {
    protected constructor() : this(
        id = "",
        matchId = "",
        playerId = "",
        createdAt = Instant.EPOCH
    )

    @PrePersist
    fun onCreate() {
        createdAt = Instant.now()
    }
}

