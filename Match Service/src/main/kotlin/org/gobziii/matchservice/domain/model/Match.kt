package org.gobziii.matchservice.domain.model

import java.time.Instant
import java.util.UUID

data class Match(
    val id: String = UUID.randomUUID().toString(),
    val player1Id: String,
    val player2Id: String? = null,
    val player1Deck: List<String>,
    val player2Deck: List<String>? = null,
    val botDifficulty: BotDifficulty? = null,
    val gameMode: MatchGameMode = MatchGameMode.MATCHMAKING,
    val modifiers: List<String> = emptyList(),
    val boardElements: Map<Int, String> = emptyMap(),
    val status: MatchStatus = MatchStatus.SEARCHING,
    val currentTurn: String? = null,
    val moves: MutableList<Move> = mutableListOf(),
    val result: MatchResult? = null,
    val startedAt: Instant? = null,
    val turnDeadlineAt: Instant? = null,
    val finishedAt: Instant? = null,
    val createdAt: Instant = Instant.now(),
)

enum class MatchStatus {
    SEARCHING,
    STARTED,
    IN_PROGRESS,
    FINISHED,
    CANCELED
}

enum class MatchResult {
    PLAYER1_WIN,
    PLAYER2_WIN,
    DRAW
}

enum class BotDifficulty {
    EASY,
    MEDIUM,
    HARD;

    fun apiValue(): String = name.lowercase()
}

