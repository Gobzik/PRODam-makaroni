package org.gobziii.serservice.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.PrePersist
import jakarta.persistence.PreUpdate
import jakarta.persistence.Table
import org.gobziii.serservice.domain.model.UserStatus
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "users")
class UserEntity(
    @Id
    val id: String = UUID.randomUUID().toString(),
    @Column(name = "email", nullable = false, unique = true)
    var email: String,
    @Column(name = "password_hash", nullable = false)
    var passwordHash: String,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: UserStatus = UserStatus.ACTIVE,
    @Column(name = "display_name", nullable = false)
    var displayName: String,
    @Column(name = "avatar_url")
    var avatarUrl: String? = null,
    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
    @Column(name = "last_login_at")
    var lastLoginAt: Instant? = null
) {
    protected constructor() : this(
        email = "",
        passwordHash = "",
        status = UserStatus.ACTIVE,
        displayName = "",
        avatarUrl = null,
        createdAt = Instant.EPOCH,
        updatedAt = Instant.EPOCH,
        lastLoginAt = null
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

