package org.gobziii.matchservice.domain.model

import java.time.Instant

data class MatchmakingRequest(
    val playerId: String,
    val deckId: String,
    val deckCards: List<String>,
    val mmr: Int = 1000,
    val gameMode: MatchGameMode = MatchGameMode.MATCHMAKING,
    val startWithBot: Boolean = false,
    val targetPlayerId: String? = null,
    val targetDeckId: String? = null,
    val targetDeckCards: List<String>? = null,
    val targetMmr: Int? = null,
    val timestamp: Instant = Instant.now(),
    /** Конкретные модификаторы, выбранные игроком. null = использовать случайные. */
    val requestedModifiers: List<String>? = null,
)

enum class MatchGameMode {
    MATCHMAKING,
    BOT,
    FRIEND
}

data class MatchmakingResult(
    val matchId: String,
    val opponentId: String,
    val opponentMmr: Int,
)