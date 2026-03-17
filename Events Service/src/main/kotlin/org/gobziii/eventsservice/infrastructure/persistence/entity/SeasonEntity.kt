package org.gobziii.eventsservice.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.PreUpdate
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "season")
class SeasonEntity(
    @Id
    val id: String = UUID.randomUUID().toString(),
    @Column(nullable = false)
    var name: String,
    @Column(name = "starts_at", nullable = false)
    var startsAt: Instant,
    @Column(name = "ends_at", nullable = false)
    var endsAt: Instant,
    @Column(name = "is_active", nullable = false)
    var isActive: Boolean = false,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()
) {
    protected constructor() : this(
        name = "",
        startsAt = Instant.EPOCH,
        endsAt = Instant.EPOCH
    )

    @PreUpdate
    fun onUpdate() {
        updatedAt = Instant.now()
    }
}

