package org.gobziii.matchservice.domain.model

import java.time.Instant

data class Move(
    val playerId: String,
    val cardId: String,
    val position: Int,
    val timestamp: Instant = Instant.now(),
)
