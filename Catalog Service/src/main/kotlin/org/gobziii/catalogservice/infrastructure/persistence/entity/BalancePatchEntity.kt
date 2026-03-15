package org.gobziii.catalogservice.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "balance_patches")
class BalancePatchEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    @Column(name = "card_id", nullable = false)
    var cardId: String,
    @Column(name = "author_id", nullable = false)
    var authorId: String,
    @Column(nullable = false)
    var reason: String,
    @Column(name = "patch_payload", nullable = false, columnDefinition = "TEXT")
    var patchPayload: String,
    @Column(name = "applied_version", nullable = false)
    var appliedVersion: Long,
    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.now()
) {
    protected constructor() : this(
        id = 0,
        cardId = "",
        authorId = "",
        reason = "",
        patchPayload = "{}",
        appliedVersion = 1,
        createdAt = Instant.EPOCH
    )
}

