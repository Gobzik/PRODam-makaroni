package org.gobziii.matchservice.domain.model

import java.time.Instant
import java.util.UUID

data class Move(
    val moveId: String = UUID.randomUUID().toString(),
    val playerId: String,
    val cardId: String,
    val position: Int,
    val timestamp: Instant = Instant.now(),
)
