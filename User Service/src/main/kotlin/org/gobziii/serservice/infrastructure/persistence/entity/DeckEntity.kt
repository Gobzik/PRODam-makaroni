package org.gobziii.serservice.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.PrePersist
import jakarta.persistence.PreUpdate
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "decks")
class DeckEntity(
    @Id
    val id: String = UUID.randomUUID().toString(),
    @Column(name = "user_id", nullable = false)
    var userId: String,
    @Column(nullable = false)
    var name: String,
    @Column(name = "card_ids", nullable = false)
    var cardIds: String,
    @Column(name = "is_active", nullable = false)
    var isActive: Boolean = false,
    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()
) {
    protected constructor() : this(
        userId = "",
        name = "",
        cardIds = "",
        isActive = false,
        createdAt = Instant.EPOCH,
        updatedAt = Instant.EPOCH
    )

    @PrePersist
    fun onCreate() {
        val now = Instant.now()
        createdAt = now
        updatedAt = now
    }

    @PreUpdate
    fun onUpdate() {
        updatedAt = Instant.now()
    }
}

