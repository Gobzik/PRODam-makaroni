package org.gobziii.serservice.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.IdClass
import jakarta.persistence.Table
import java.io.Serializable
import java.time.Instant

@Entity
@Table(name = "player_friends")
@IdClass(PlayerFriendKey::class)
class PlayerFriendEntity(
    @Id
    @Column(name = "player_id", nullable = false)
    var playerId: String,
    @Id
    @Column(name = "friend_id", nullable = false)
    var friendId: String,
    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.now()
) {
    protected constructor() : this("", "", Instant.EPOCH)
}

data class PlayerFriendKey(
    var playerId: String = "",
    var friendId: String = ""
) : Serializable

