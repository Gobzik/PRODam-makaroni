package org.gobziii.serservice.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.IdClass
import jakarta.persistence.Table
import java.io.Serializable
import java.time.Instant

@Entity
@Table(name = "friend_requests")
@IdClass(FriendRequestKey::class)
class FriendRequestEntity(
    @Id
    @Column(name = "requester_id", nullable = false)
    var requesterId: String,
    @Id
    @Column(name = "recipient_id", nullable = false)
    var recipientId: String,
    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.now()
) {
    protected constructor() : this("", "", Instant.EPOCH)
}

data class FriendRequestKey(
    var requesterId: String = "",
    var recipientId: String = ""
) : Serializable

