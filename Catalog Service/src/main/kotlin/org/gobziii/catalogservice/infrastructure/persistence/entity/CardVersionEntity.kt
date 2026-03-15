package org.gobziii.catalogservice.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "card_versions")
class CardVersionEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    @Column(name = "card_id", nullable = false)
    var cardId: String,
    @Column(nullable = false)
    var version: Long,
    @Column(nullable = false, columnDefinition = "TEXT")
    var snapshot: String,
    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.now()
) {
    protected constructor() : this(
        id = 0,
        cardId = "",
        version = 1,
        snapshot = "{}",
        createdAt = Instant.EPOCH
    )
}


