package org.gobziii.matchservice.domain.model

import java.time.Instant

data class MatchmakingRequest(
    val playerId: String,
    val deckId: String,
    val deckCards: List<String>,
    val mmr: Int = 1000,
    val timestamp: Instant = Instant.now(),
)

data class MatchmakingResult(
    val matchId: String,
    val opponentId: String,
    val opponentMmr: Int,
)