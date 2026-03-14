package org.gobziii.serservice.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "refresh_tokens")
class RefreshTokenEntity(
    @Id
    val id: String = UUID.randomUUID().toString(),
    @Column(name = "user_id", nullable = false)
    var userId: String,
    @Column(name = "token_hash", nullable = false, unique = true)
    var tokenHash: String,
    @Column(name = "expires_at", nullable = false)
    var expiresAt: Instant,
    @Column(name = "revoked_at")
    var revokedAt: Instant? = null,
    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.now()
) {
    constructor() : this(
        id = UUID.randomUUID().toString(),
        userId = "",
        tokenHash = "",
        expiresAt = Instant.EPOCH,
        revokedAt = null,
        createdAt = Instant.EPOCH
    )
}

