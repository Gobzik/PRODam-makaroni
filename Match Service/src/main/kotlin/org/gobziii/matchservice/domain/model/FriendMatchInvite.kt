package org.gobziii.matchservice.domain.model

import java.time.Instant

data class FriendMatchInvite(
    val id: String,
    val challengerId: String,
    val targetPlayerId: String,
    val request: MatchmakingRequest,
    val createdAt: Instant = Instant.now(),
    val status: FriendMatchInviteStatus = FriendMatchInviteStatus.PENDING
)

enum class FriendMatchInviteStatus {
    PENDING,
    ACCEPTED,
    REJECTED
}

